package com.example.controller;

import com.example.common.CurrentUser;
import com.example.common.CurrentUserProvider;
import com.example.entity.Flower;
import com.example.entity.FlowerStatus;
import com.example.exception.GlobalExceptionHandler;
import com.example.service.FlowerService;
import com.github.pagehelper.PageInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 花束接口层测试：未登录 401、非商家 403、归属从请求身份取、上下架走本人。
 */
@ExtendWith(MockitoExtension.class)
class FlowerControllerTest {

    @Mock
    private FlowerService flowerService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        FlowerController controller = new FlowerController(flowerService, new CurrentUserProvider(true));
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void addWithoutLoginReturns401() throws Exception {
        mockMvc.perform(post("/flower/add")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"红玫瑰\"}"))
                .andExpect(jsonPath("$.code").value("401"));

        verify(flowerService, never()).add(any(), anyInt());
    }

    @Test
    void addUsesLoginMerchantInsteadOfRequestBody() throws Exception {
        when(flowerService.add(any(Flower.class), eq(7))).thenReturn(flower(FlowerStatus.OFF_SHELF));

        mockMvc.perform(post("/flower/add")
                        .header("X-User-Id", "7")
                        .header("X-User-Role", "EMPLOYEE")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"红玫瑰\",\"merchantId\":999}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("200"))
                .andExpect(jsonPath("$.data.status").value("OFF_SHELF"));

        verify(flowerService).add(any(Flower.class), eq(7));
    }

    @Test
    void adminCannotPublish() throws Exception {
        mockMvc.perform(put("/flower/publish/3")
                        .header("X-User-Id", "1")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(jsonPath("$.code").value("403"));

        verify(flowerService, never()).publish(anyInt(), anyInt());
    }

    @Test
    void publishUsesLoginMerchant() throws Exception {
        when(flowerService.publish(3, 7)).thenReturn(flower(FlowerStatus.ON_SHELF));

        mockMvc.perform(put("/flower/publish/3")
                        .header("X-User-Id", "7")
                        .header("X-User-Role", "EMPLOYEE"))
                .andExpect(jsonPath("$.code").value("200"))
                .andExpect(jsonPath("$.data.status").value("ON_SHELF"));

        verify(flowerService).publish(3, 7);
    }

    @Test
    void employeeSelectPageOnlyReturnsOwnBouquets() throws Exception {
        when(flowerService.selectMyPage(7, "玫瑰", null, 1, 5))
                .thenReturn(new PageInfo<>(List.of(flower(FlowerStatus.OFF_SHELF))));

        mockMvc.perform(get("/flower/selectPage")
                        .header("X-User-Id", "7")
                        .header("X-User-Role", "EMPLOYEE")
                        .param("keyword", "玫瑰")
                        .param("pageNum", "1")
                        .param("pageSize", "5"))
                .andExpect(jsonPath("$.code").value("200"));

        verify(flowerService).selectMyPage(7, "玫瑰", null, 1, 5);
        verify(flowerService, never()).selectPage(any(), any(), any(), any());
    }

    @Test
    void customerCannotUseManagementList() throws Exception {
        // 模拟 C6 拦截器写入的登录身份：顾客已登录，但没有管理列表权限
        mockMvc.perform(get("/flower/selectPage")
                        .requestAttr(CurrentUserProvider.REQUEST_ATTRIBUTE, new CurrentUser(5, "CUSTOMER")))
                .andExpect(jsonPath("$.code").value("403"));

        verify(flowerService, never()).selectMyPage(anyInt(), any(), any(), any(), any());
    }

    @Test
    void adminDeletePassesAdminIdentity() throws Exception {
        mockMvc.perform(delete("/flower/deleteById/3")
                        .header("X-User-Id", "1")
                        .header("X-User-Role", "ADMIN"))
                .andExpect(jsonPath("$.code").value("200"));

        verify(flowerService).deleteById(3, new CurrentUser(1, "ADMIN"));
    }

    @Test
    void invalidIdReturns400() throws Exception {
        mockMvc.perform(put("/flower/publish/0")
                        .header("X-User-Id", "7")
                        .header("X-User-Role", "EMPLOYEE"))
                .andExpect(jsonPath("$.code").value("400"));
    }

    private Flower flower(FlowerStatus status) {
        Flower flower = new Flower();
        flower.setId(3);
        flower.setName("红玫瑰");
        flower.setPrice(new BigDecimal("199.00"));
        flower.setStock(10);
        flower.setImage("http://localhost:9091/files/download/a.png");
        flower.setStatus(status);
        return flower;
    }
}
