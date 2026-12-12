package com.example.common;

/**
 * 当前请求的登录身份（花束业务视角）。
 *
 * <p>由 {@link CurrentUserProvider} 从登录拦截器写入请求的
 * {@link com.example.auth.CurrentUser} 转换而来。</p>
 *
 * @param id   登录主体 id：商家对应 {@code employee.id}，管理员对应 {@code admin.id}，顾客对应 {@code customer.id}
 * @param role 角色：{@code ADMIN}、{@code EMPLOYEE} 或 {@code CUSTOMER}
 */
public record CurrentUser(int id, String role) {

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }

    public boolean isEmployee() {
        return "EMPLOYEE".equals(role);
    }

    public boolean isCustomer() {
        return "CUSTOMER".equals(role);
    }
}
