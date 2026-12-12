package com.example.common;

import com.example.exception.CustomException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 当前登录用户。
 * <p>
 * C6（登录与角色）合入前，用请求头 {@code X-User-Id} 兜底，仅用于本地联调；
 * C6 合入后应替换为拦截器解析的 token 身份，本类只保留取 id 的方法，调用方无需改动。
 */
public final class CurrentUser {

    /** 开发期身份头，C6 合入后移除 */
    private static final String DEV_HEADER = "X-User-Id";

    private CurrentUser() {
    }

    public static Integer id() {
        ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            throw new CustomException("未登录：缺少请求上下文");
        }
        HttpServletRequest request = attrs.getRequest();
        String raw = request.getHeader(DEV_HEADER);
        if (raw == null || raw.isBlank()) {
            throw new CustomException("未登录：缺少身份信息");
        }
        try {
            return Integer.valueOf(raw.trim());
        } catch (NumberFormatException e) {
            throw new CustomException("未登录：身份信息格式不正确");
        }
    }
}
