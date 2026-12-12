package com.example.common;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/**
 * 解析“当前登录用户”，供需要归属校验的接口使用。
 *
 * <p>登录鉴权（分工表 C6）已在 {@code com.example.auth.AuthWebConfiguration} 的拦截器里
 * 解析 {@code Authorization: Bearer <token>}，并把 {@link com.example.auth.CurrentUser}
 * 写入请求属性 {@link com.example.auth.CurrentUser#ATTRIBUTE}；本类优先读取该属性。</p>
 *
 * <p>为了让“发布/管理花束”的接口层测试可以脱离登录拦截器单独跑，
 * 保留了 {@code X-User-Id} / {@code X-User-Role} 的兜底读取，但它只在
 * {@code app.auth.dev-header-identity=true} 时生效，配置默认 {@code false}。
 * 生产/联调环境请保持关闭，否则身份可被伪造。无论身份来自哪里，
 * 业务层仍然会用 id 去数据库核对花束归属。</p>
 */
@Component
public class CurrentUserProvider {

    /**
     * 兼容旧代码的请求属性名。C6 合入后拦截器写入的是
     * {@link com.example.auth.CurrentUser#ATTRIBUTE}，本常量仅用于测试里显式注入身份。
     */
    public static final String REQUEST_ATTRIBUTE = CurrentUserProvider.class.getName() + ".USER";

    private final boolean devHeaderIdentity;

    public CurrentUserProvider(@Value("${app.auth.dev-header-identity:false}") boolean devHeaderIdentity) {
        this.devHeaderIdentity = devHeaderIdentity;
    }

    /** 要求已登录，否则返回 401。 */
    public CurrentUser require(HttpServletRequest request) {
        CurrentUser user = resolve(request);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请先登录");
        }
        return user;
    }

    /** 要求商家（EMPLOYEE），否则返回 401/403。 */
    public CurrentUser requireEmployee(HttpServletRequest request) {
        CurrentUser user = require(request);
        if (!user.isEmployee()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "只有商家可以执行该操作");
        }
        return user;
    }

    /** 要求商家或管理员，用于内容管理类操作。 */
    public CurrentUser requireEmployeeOrAdmin(HttpServletRequest request) {
        CurrentUser user = require(request);
        if (!user.isEmployee() && !user.isAdmin()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "没有权限执行该操作");
        }
        return user;
    }

    private CurrentUser resolve(HttpServletRequest request) {
        // 1) 登录拦截器写入的正式身份
        Object attribute = request.getAttribute(com.example.auth.CurrentUser.ATTRIBUTE);
        if (attribute instanceof com.example.auth.CurrentUser user) {
            return new CurrentUser(user.id(), user.role().name());
        }
        // 2) 测试/本地联调时的显式请求属性
        Object legacy = request.getAttribute(REQUEST_ATTRIBUTE);
        if (legacy instanceof CurrentUser user) {
            return user;
        }
        // 3) 仅在开关打开时接受临时身份头
        if (!devHeaderIdentity) {
            return null;
        }
        String rawId = request.getHeader("X-User-Id");
        String role = request.getHeader("X-User-Role");
        if (rawId == null || role == null) {
            return null;
        }
        String normalizedRole = role.trim();
        if (!"ADMIN".equals(normalizedRole) && !"EMPLOYEE".equals(normalizedRole)
                && !"CUSTOMER".equals(normalizedRole)) {
            return null;
        }
        try {
            int id = Integer.parseInt(rawId.trim());
            return id > 0 ? new CurrentUser(id, normalizedRole) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
