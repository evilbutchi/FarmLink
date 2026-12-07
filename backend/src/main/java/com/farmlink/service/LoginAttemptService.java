package com.farmlink.service;

import com.farmlink.exception.TooManyAttemptsException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginAttemptService {

    private record Attempts(int failures, Instant expiresAt) {}

    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();
    private final int maxAttempts;
    private final Duration window;

    public LoginAttemptService(@Value("${app.login.max-attempts}") int maxAttempts,
                               @Value("${app.login.lock-minutes}") long lockMinutes) {
        this.maxAttempts = maxAttempts;
        this.window = Duration.ofMinutes(lockMinutes);
    }

    public void checkAllowed(String key) {
        Attempts a = attempts.get(key);
        if (a != null && a.failures() >= maxAttempts && a.expiresAt().isAfter(Instant.now())) {
            throw new TooManyAttemptsException(
                    "Too many failed logins. Try again in " + window.toMinutes() + " minutes.");
        }
    }

    public void recordFailure(String key) {
        Instant now = Instant.now();
        attempts.values().removeIf(a -> !a.expiresAt().isAfter(now));
        attempts.merge(key, new Attempts(1, now.plus(window)),
                (old, fresh) -> new Attempts(old.failures() + 1, fresh.expiresAt()));
    }

    public void reset(String key) {
        attempts.remove(key);
    }
}
