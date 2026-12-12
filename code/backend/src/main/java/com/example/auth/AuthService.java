package com.example.auth;

import com.example.entity.Account;
import com.example.mapper.AccountPasswordMapper;
import com.example.mapper.AdminMapper;
import com.example.mapper.CustomerMapper;
import com.example.mapper.EmployeeMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;

@Service
public class AuthService {
    private final AdminMapper admins;
    private final EmployeeMapper employees;
    private final CustomerMapper customers;
    private final AccountPasswordMapper passwords;
    private final AuthSessions sessions;

    AuthService(AdminMapper admins, EmployeeMapper employees, CustomerMapper customers,
                AccountPasswordMapper passwords, AuthSessions sessions) {
        this.admins = admins;
        this.employees = employees;
        this.customers = customers;
        this.passwords = passwords;
        this.sessions = sessions;
    }

    public LoginResult login(String username, String password, Role role) {
        if (username == null || username.isBlank() || role == null) {
            throw invalidCredentials();
        }
        Account account = switch (role) {
            case ADMIN -> admins.selectByUsername(username);
            case EMPLOYEE -> employees.selectByUsername(username);
            case CUSTOMER -> customers.selectByUsername(username);
        };
        if (!hasRole(account, role) || !Passwords.matches(password, account.getPassword())) {
            throw invalidCredentials();
        }
        CurrentUser user = new CurrentUser(account.getId(), role);
        if (!Passwords.isEncoded(account.getPassword())) {
            String hash = Passwords.encode(password);
            if (passwords.replacePassword(role, user.id(), account.getPassword(), hash) == 1) {
                account.setPassword(hash);
            } else {
                account = findAccount(user);
                if (!hasRole(account, role) || !Passwords.isEncoded(account.getPassword())
                        || !Passwords.matches(password, account.getPassword())) {
                    throw invalidCredentials();
                }
            }
        }
        return new LoginResult(sessions.issue(user, account.getPassword()), account);
    }

    public CurrentUser authenticate(String token) {
        AuthSessions.Session session = sessions.find(token);
        if (session == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请登录");
        }
        Account account = findAccount(session.user());
        if (!hasRole(account, session.user().role())
                || !Objects.equals(account.getPassword(), session.passwordHash())) {
            sessions.revoke(token);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "登录已失效");
        }
        return session.user();
    }

    public void changePassword(CurrentUser user, String oldPassword, String newPassword) {
        Account account = findAccount(user);
        if (!hasRole(account, user.role()) || !Passwords.matches(oldPassword, account.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "原密码错误");
        }
        String hash = Passwords.encode(newPassword);
        if (passwords.replacePassword(user.role(), user.id(), account.getPassword(), hash) != 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "密码已变更，请重新登录");
        }
    }

    public void logout(String token) {
        sessions.revoke(token);
    }

    private Account findAccount(CurrentUser user) {
        return switch (user.role()) {
            case ADMIN -> admins.selectById(user.id());
            case EMPLOYEE -> employees.selectById(user.id());
            case CUSTOMER -> customers.selectById(user.id());
        };
    }

    private static boolean hasRole(Account account, Role role) {
        return account != null && role.name().equals(account.getRole());
    }

    private static ResponseStatusException invalidCredentials() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "账号或密码错误");
    }

    public record LoginResult(String token, Account user) {}
}
