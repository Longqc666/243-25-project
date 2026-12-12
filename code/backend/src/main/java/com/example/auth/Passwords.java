package com.example.auth;

import cn.hutool.crypto.digest.BCrypt;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.regex.Pattern;

public final class Passwords {
    private static final Pattern BCRYPT = Pattern.compile("\\$2a\\$(?:0[4-9]|[12][0-9]|3[01])\\$[./A-Za-z0-9]{53}");

    private Passwords() {}

    public static String encode(String password) {
        if (!isUsable(password)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "密码不能为空且最多为 72 个 UTF-8 字节");
        }
        return BCrypt.hashpw(password, BCrypt.gensalt(10));
    }

    static boolean isEncoded(String stored) {
        return stored != null && BCRYPT.matcher(stored).matches();
    }

    static boolean matches(String password, String stored) {
        if (!isUsable(password) || stored == null) {
            return false;
        }
        if (isEncoded(stored)) {
            return BCrypt.checkpw(password, stored);
        }
        return MessageDigest.isEqual(password.getBytes(StandardCharsets.UTF_8),
                stored.getBytes(StandardCharsets.UTF_8));
    }

    private static boolean isUsable(String password) {
        return password != null && !password.isBlank()
                && password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
