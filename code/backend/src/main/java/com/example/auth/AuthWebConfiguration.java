package com.example.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Arrays;

@Configuration
public class AuthWebConfiguration implements WebMvcConfigurer {
    private final AuthService auth;

    public AuthWebConfiguration(AuthService auth) {
        this.auth = auth;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                CurrentUser user = auth.authenticate(bearer(request.getHeader(HttpHeaders.AUTHORIZATION)));
                if (handler instanceof HandlerMethod method) {
                    AllowedRoles roles = method.getMethodAnnotation(AllowedRoles.class);
                    if (roles == null) {
                        roles = method.getBeanType().getAnnotation(AllowedRoles.class);
                    }
                    if (roles != null && !Arrays.asList(roles.value()).contains(user.role())) {
                        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "当前角色无权执行此操作");
                    }
                }
                request.setAttribute(CurrentUser.ATTRIBUTE, user);
                return true;
            }
        }).excludePathPatterns("/", "/login", "/files/download/*", "/error");
    }

    public static String bearer(String authorization) {
        if (authorization == null || !authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return null;
        }
        return authorization.substring(7);
    }
}
