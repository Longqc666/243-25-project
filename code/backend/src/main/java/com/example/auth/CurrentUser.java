package com.example.auth;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public record CurrentUser(int id, Role role) {
    public static final String ATTRIBUTE = "currentUser";

    public void requireOwnerOrAdmin(Integer accountId) {
        if (role != Role.ADMIN && (accountId == null || accountId != id)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权操作其他账户");
        }
    }
}
