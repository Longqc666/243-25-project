package com.example.auth;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Component
class AuthSessions {
    private static final Duration SESSION_DURATION = Duration.ofHours(8);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final Clock clock;
    private final ConcurrentMap<String, Session> sessions = new ConcurrentHashMap<>();

    AuthSessions() {
        this(Clock.systemUTC());
    }

    AuthSessions(Clock clock) {
        this.clock = clock;
    }

    String issue(CurrentUser user, String passwordHash) {
        Instant now = clock.instant();
        sessions.values().removeIf(session -> !session.expiresAt().isAfter(now));
        byte[] random = new byte[32];
        RANDOM.nextBytes(random);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        sessions.put(token, new Session(user, passwordHash, now.plus(SESSION_DURATION)));
        return token;
    }

    Session find(String token) {
        if (token == null) {
            return null;
        }
        Session session = sessions.get(token);
        if (session != null && !session.expiresAt().isAfter(clock.instant())) {
            sessions.remove(token, session);
            return null;
        }
        return session;
    }

    void revoke(String token) {
        if (token != null) {
            sessions.remove(token);
        }
    }

    record Session(CurrentUser user, String passwordHash, Instant expiresAt) {}
}
