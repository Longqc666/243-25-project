package com.example.common;

/**
 * 当前请求的登录身份。
 *
 * @param id   登录主体 id：商家对应 {@code employee.id}，管理员对应 {@code admin.id}
 * @param role 角色：{@code ADMIN} 或 {@code EMPLOYEE}
 */
public record CurrentUser(int id, String role) {

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }

    public boolean isEmployee() {
        return "EMPLOYEE".equals(role);
    }
}
