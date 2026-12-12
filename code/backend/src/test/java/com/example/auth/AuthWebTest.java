package com.example.auth;

import com.example.common.CurrentUserProvider;
import com.example.controller.CustomerController;
import com.example.controller.FlowerController;
import com.example.controller.OrdersController;
import com.example.controller.WebController;
import com.example.entity.Admin;
import com.example.entity.Customer;
import com.example.entity.Employee;
import com.example.exception.GlobalExceptionHandler;
import com.example.mapper.AccountPasswordMapper;
import com.example.mapper.AdminMapper;
import com.example.mapper.CustomerMapper;
import com.example.mapper.EmployeeMapper;
import com.example.mapper.FlowerMapper;
import com.example.mapper.OrdersMapper;
import com.example.service.CustomerService;
import com.example.service.FlowerService;
import com.example.service.OrdersService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(SpringExtension.class)
@WebAppConfiguration
@ContextConfiguration(classes = AuthWebTest.WebConfiguration.class)
class AuthWebTest {
    private static final String EXAMPLE_PASSWORD = "test-old-password";
    private static final String HASH = Passwords.encode(EXAMPLE_PASSWORD);

    @Autowired private WebApplicationContext context;
    @Autowired private CustomerMapper customers;
    @Autowired private EmployeeMapper employees;
    @Autowired private AdminMapper admins;
    @Autowired private AccountPasswordMapper passwords;
    @Autowired private FlowerService flowers;
    @Autowired private OrdersMapper orders;

    private MockMvc mvc;
    private Customer customer;

    @BeforeEach
    void setUp() {
        reset(customers, employees, admins, passwords, flowers, orders);
        customer = new Customer();
        customer.setId(7);
        customer.setUsername("customer");
        customer.setRole("CUSTOMER");
        customer.setPassword(HASH);
        when(customers.selectByUsername("customer")).thenReturn(customer);
        when(customers.selectById(7)).thenReturn(customer);
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void loginReturnsBearerTokenAndSafeUser() throws Exception {
        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON)
                        .content(credentials("customer", "CUSTOMER", EXAMPLE_PASSWORD)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.token").isString())
                .andExpect(jsonPath("$.data.user.id").value(7))
                .andExpect(jsonPath("$.data.user.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.data.user.password").doesNotExist());
    }

    @Test
    void rejectsWrongPassword() throws Exception {
        mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON)
                        .content(credentials("customer", "CUSTOMER", "incorrect")))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.data").isEmpty());
        verifyNoInteractions(passwords);
    }

    @Test
    void legacyLoginHashesPasswordBeforeIssuingToken() throws Exception {
        customer.setPassword(EXAMPLE_PASSWORD);
        when(passwords.replacePassword(eq(Role.CUSTOMER), eq(7), eq(EXAMPLE_PASSWORD), anyString()))
                .thenReturn(1);
        assertThat(login("customer", "CUSTOMER")).isNotBlank();
        ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
        verify(passwords).replacePassword(eq(Role.CUSTOMER), eq(7), eq(EXAMPLE_PASSWORD), hash.capture());
        assertThat(hash.getValue()).isNotEqualTo(EXAMPLE_PASSWORD);
        assertThat(Passwords.isEncoded(hash.getValue())).isTrue();
        assertThat(Passwords.matches(EXAMPLE_PASSWORD, hash.getValue())).isTrue();
    }

    @Test
    void rejectsUnauthenticatedWrite() throws Exception {
        mvc.perform(post("/flower/add").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("401"));
        verifyNoInteractions(flowers);
    }

    @Test
    void customerCannotChangeFlowersOrAnotherProfile() throws Exception {
        String token = login("customer", "CUSTOMER");
        mvc.perform(get("/flower/selectPage").header("Authorization", token))
                .andExpect(status().isForbidden());
        mvc.perform(put("/flower/update").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("403"));
        mvc.perform(put("/customer/update").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"id\":8}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(flowers);
    }

    @Test
    void customerOrderFilterComesFromTokenOnly() throws Exception {
        when(orders.selectPage(7, null, null, null)).thenReturn(List.of());
        mvc.perform(get("/orders/selectPage").header("Authorization", login("customer", "CUSTOMER"))
                        .param("customerId", "8").param("role", "ADMIN"))
                .andExpect(status().isOk());
        verify(orders).selectPage(7, null, null, null);
    }

    @Test
    void ownProfileAcceptsAnElevenDigitPhoneNumber() throws Exception {
        mvc.perform(put("/customer/update").header("Authorization", login("customer", "CUSTOMER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":7,\"name\":\"Customer\",\"phone\":\"13800138000\"}"))
                .andExpect(status().isOk());
        ArgumentCaptor<Customer> updated = ArgumentCaptor.forClass(Customer.class);
        verify(customers).updateOwnProfile(updated.capture());
        assertThat(updated.getValue().getPhone()).isEqualTo("13800138000");
    }

    @Test
    void employeeOnlySeesTheirStore() throws Exception {
        Employee employee = new Employee();
        employee.setId(8);
        employee.setUsername("employee");
        employee.setRole("EMPLOYEE");
        employee.setPassword(HASH);
        when(employees.selectByUsername("employee")).thenReturn(employee);
        when(employees.selectById(8)).thenReturn(employee);
        String token = login("employee", "EMPLOYEE");
        mvc.perform(get("/orders/selectPage").header("Authorization", token)
                        .param("merchantId", "9").param("customerId", "7"))
                .andExpect(status().isOk());
        verify(orders).selectPage(null, 8, null, null);
    }

    @Test
    void administratorReadsTheFlowerListButOnlyEmployeesPublish() throws Exception {
        String token = loginAsAdmin();
        mvc.perform(get("/flower/selectPage").header("Authorization", token))
                .andExpect(status().isOk());
        // 发布/编辑只属于商家；管理员可以读列表和做内容清理（删除）
        mvc.perform(post("/flower/add").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(put("/flower/update").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/flower/deleteById/1").header("Authorization", token))
                .andExpect(status().isOk());
    }

    @Test
    void selfRegistrationIsUnavailable() throws Exception {
        mvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON)
                        .content(credentials("new-customer", "ADMIN", EXAMPLE_PASSWORD)))
                .andExpect(status().is4xxClientError());
        verifyNoInteractions(customers);
    }

    @Test
    void administratorCreatesCustomerWithHashedPasswordAndFixedRole() throws Exception {
        mvc.perform(post("/customer/add").header("Authorization", loginAsAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials("new-customer", "ADMIN", EXAMPLE_PASSWORD)))
                .andExpect(status().isOk());
        ArgumentCaptor<Customer> inserted = ArgumentCaptor.forClass(Customer.class);
        verify(customers).insert(inserted.capture());
        assertThat(inserted.getValue().getRole()).isEqualTo("CUSTOMER");
        assertThat(Passwords.isEncoded(inserted.getValue().getPassword())).isTrue();
        assertThat(Passwords.matches(EXAMPLE_PASSWORD, inserted.getValue().getPassword())).isTrue();
    }

    @Test
    void passwordChangeUsesAuthenticatedIdAndInvalidatesOldSession() throws Exception {
        String token = login("customer", "CUSTOMER");
        when(passwords.replacePassword(eq(Role.CUSTOMER), eq(7), eq(HASH), anyString()))
                .thenAnswer(invocation -> {
                    customer.setPassword(invocation.getArgument(3));
                    return 1;
                });
        mvc.perform(put("/updatePassword").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"another-account","role":"ADMIN",
                                 "password":"test-old-password","newPassword":"test-new-password"}
                                """))
                .andExpect(status().isOk());
        verify(passwords).replacePassword(eq(Role.CUSTOMER), eq(7), eq(HASH), anyString());
        assertThat(Passwords.matches("test-new-password", customer.getPassword())).isTrue();
        mvc.perform(get("/orders/selectPage").header("Authorization", token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevokesToken() throws Exception {
        String token = login("customer", "CUSTOMER");
        mvc.perform(post("/logout").header("Authorization", token)).andExpect(status().isOk());
        mvc.perform(get("/orders/selectPage").header("Authorization", token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void passwordUpdateUsesOnlyTheRoleTableAndComparesTheStoredValue() {
        var configuration = new org.apache.ibatis.session.Configuration();
        configuration.addMapper(AccountPasswordMapper.class);
        var statement = configuration.getMappedStatement(AccountPasswordMapper.class.getName() + ".replacePassword");
        for (Role role : Role.values()) {
            var sql = statement.getBoundSql(Map.of("role", role, "id", 7,
                    "expected", "previous", "replacement", "next"));
            assertThat(sql.getSql()).contains("UPDATE " + role.getTableName() + " SET password = ?")
                    .contains("WHERE id = ? AND BINARY password = BINARY ?");
        }
    }

    private String loginAsAdmin() throws Exception {
        Admin admin = new Admin();
        admin.setId(1);
        admin.setUsername("admin-fixture");
        admin.setRole("ADMIN");
        admin.setPassword(HASH);
        when(admins.selectByUsername("admin-fixture")).thenReturn(admin);
        when(admins.selectById(1)).thenReturn(admin);
        return login("admin-fixture", "ADMIN");
    }

    private String login(String username, String role) throws Exception {
        var response = mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON)
                        .content(credentials(username, role, EXAMPLE_PASSWORD)))
                .andExpect(status().isOk()).andReturn().getResponse();
        String token = new ObjectMapper().readTree(response.getContentAsString()).at("/data/token").asText();
        assertThat(token).isNotBlank();
        return "Bearer " + token;
    }

    private static String credentials(String username, String role, String password) {
        return "{\"username\":\"%s\",\"role\":\"%s\",\"password\":\"%s\"}"
                .formatted(username, role, password);
    }

    @Configuration
    @EnableWebMvc
    @Import({AuthWebConfiguration.class, AuthService.class, AuthSessions.class,
            GlobalExceptionHandler.class, WebController.class, CustomerController.class,
            OrdersController.class, FlowerController.class, CurrentUserProvider.class,
            CustomerService.class, OrdersService.class})
    static class WebConfiguration {
        @Bean AdminMapper adminMapper() { return mock(AdminMapper.class); }
        @Bean EmployeeMapper employeeMapper() { return mock(EmployeeMapper.class); }
        @Bean CustomerMapper customerMapper() { return mock(CustomerMapper.class); }
        @Bean AccountPasswordMapper accountPasswordMapper() { return mock(AccountPasswordMapper.class); }
        @Bean FlowerMapper flowerMapper() { return mock(FlowerMapper.class); }
        @Bean OrdersMapper ordersMapper() { return mock(OrdersMapper.class); }
        @Bean FlowerService flowerService() { return mock(FlowerService.class); }
    }
}
