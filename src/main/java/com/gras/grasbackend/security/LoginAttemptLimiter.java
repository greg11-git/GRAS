package com.gras.grasbackend.security;

import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class LoginAttemptLimiter {
    private static final int MAX_FAILURES = 10;
    private static final int MAX_TRACKED_ADDRESSES = 10_000;
    private static final Duration WINDOW = Duration.ofMinutes(15);

    private final Clock clock;
    private final Map<String, Attempt> attempts = new LinkedHashMap<>();

    public LoginAttemptLimiter() { this(Clock.systemUTC()); }

    LoginAttemptLimiter(Clock clock) { this.clock = clock; }

    public synchronized boolean isBlocked(String address) {
        Attempt attempt = activeAttempt(address);
        return attempt != null && attempt.failures >= MAX_FAILURES;
    }

    public synchronized void recordFailure(String address) {
        Attempt previous = activeAttempt(address);
        if (previous != null) {
            attempts.put(address, new Attempt(previous.failures + 1, previous.expiresAt));
            return;
        }
        if (attempts.size() >= MAX_TRACKED_ADDRESSES) {
            Iterator<String> oldest = attempts.keySet().iterator();
            oldest.next();
            oldest.remove();
        }
        attempts.put(address, new Attempt(1, clock.instant().plus(WINDOW)));
    }

    public synchronized void reset(String address) { attempts.remove(address); }

    private Attempt activeAttempt(String address) {
        Attempt attempt = attempts.get(address);
        if (attempt != null && !clock.instant().isBefore(attempt.expiresAt)) {
            attempts.remove(address);
            return null;
        }
        return attempt;
    }

    private record Attempt(int failures, Instant expiresAt) { }
}
