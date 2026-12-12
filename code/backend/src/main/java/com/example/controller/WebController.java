package com.example.controller;

import com.example.auth.AuthService;
import com.example.auth.AuthWebConfiguration;
import com.example.auth.CurrentUser;
import com.example.auth.Role;
import com.example.common.Result;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class WebController {
    private final AuthService auth;

    public WebController(AuthService auth) {
        this.auth = auth;
    }

    @GetMapping("/")
    public Result hello() {
        return Result.success();
    }

    @PostMapping("/login")
    public Result login(@RequestBody LoginRequest request) {
        return Result.success(auth.login(request.username(), request.password(), request.role()));
    }

    @PutMapping("/updatePassword")
    public Result updatePassword(@RequestAttribute(CurrentUser.ATTRIBUTE) CurrentUser user,
                                 @RequestBody PasswordRequest request) {
        auth.changePassword(user, request.password(), request.newPassword());
        return Result.success();
    }

    @PostMapping("/logout")
    public Result logout(@RequestHeader(HttpHeaders.AUTHORIZATION) String authorization) {
        auth.logout(AuthWebConfiguration.bearer(authorization));
        return Result.success();
    }

    record LoginRequest(String username, String password, Role role) {}
    record PasswordRequest(String password, String newPassword) {}
}
