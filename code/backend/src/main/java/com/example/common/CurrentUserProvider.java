package com.example.common;

import com.example.exception.CustomException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 解析“当前登录用户”，供需要归属校验的接口使用。
 *
 * <p>正式实现应由登录鉴权（分工表 C6）在拦截器里解析 token，并把 {@link CurrentUser}
 * 写入请求属性 {@link #REQUEST_ATTRIBUTE}；本类优先读取该属性。</p>
 *
 * <p>在 C6 合入之前，为了让花束发布/管理能先联调，允许前端通过
 * {@code X-User-Id} / {@code X-User-Role} 声明身份。该兜底只在
 * {@code app.auth.dev-header-identity=true}（默认，仅本地开发）时生效；
 * 鉴权合入后必须置为 false，否则身份可被伪造。无论哪种方式，
 * 业务层仍然会用 id 去数据库核对花束归属。</p>
 */
@Component
public class CurrentUserProvider {

    /** 鉴权拦截器写入当前用户的请求属性名。 */
    public static final String REQUEST_ATTRIBUTE = CurrentUserProvider.class.getName() + ".USER";

    private final boolean devHeaderIdentity;

    public CurrentUserProvider(@Value("${app.auth.dev-header-identity:true}") boolean devHeaderIdentity) {
        this.devHeaderIdentity = devHeaderIdentity;
    }

    /** 要求已登录，否则返回 401。 */
    public CurrentUser require(HttpServletRequest request) {
        CurrentUser user = resolve(request);
        if (user == null) {
            throw new CustomException("请先登录", "401");
        }
        return user;
    }

    /** 要求商家（EMPLOYEE），否则返回 401/403。 */
    public CurrentUser requireEmployee(HttpServletRequest request) {
        CurrentUser user = require(request);
        if (!user.isEmployee()) {
            throw new CustomException("只有商家可以执行该操作", "403");
        }
        return user;
    }

    /** 要求商家或管理员，用于内容管理类操作。 */
    public CurrentUser requireEmployeeOrAdmin(HttpServletRequest request) {
        CurrentUser user = require(request);
        if (!user.isEmployee() && !user.isAdmin()) {
            throw new CustomException("没有权限执行该操作", "403");
        }
        return user;
    }

    private CurrentUser resolve(HttpServletRequest request) {
        Object attribute = request.getAttribute(REQUEST_ATTRIBUTE);
        if (attribute instanceof CurrentUser user) {
            return user;
        }
        if (!devHeaderIdentity) {
            return null;
        }
        String rawId = request.getHeader("X-User-Id");
        String role = request.getHeader("X-User-Role");
        if (rawId == null || role == null) {
            return null;
        }
        String normalizedRole = role.trim();
        if (!"ADMIN".equals(normalizedRole) && !"EMPLOYEE".equals(normalizedRole)) {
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
