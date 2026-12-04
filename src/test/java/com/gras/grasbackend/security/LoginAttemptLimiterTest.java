package com.gras.grasbackend.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginAttemptLimiterTest {
    @Test
    void blocksRepeatedFailuresThenExpires() {
        MutableClock clock = new MutableClock();
        LoginAttemptLimiter limiter = new LoginAttemptLimiter(clock);
        for (int i = 0; i < 9; i++) limiter.recordFailure("127.0.0.1");
        assertFalse(limiter.isBlocked("127.0.0.1"));
        limiter.recordFailure("127.0.0.1");
        assertTrue(limiter.isBlocked("127.0.0.1"));
        assertFalse(limiter.isBlocked("127.0.0.2"));
        clock.advance(Duration.ofMinutes(16));
        assertFalse(limiter.isBlocked("127.0.0.1"));
    }

    @Test
    void successfulLoginClearsFailures() {
        LoginAttemptLimiter limiter = new LoginAttemptLimiter(new MutableClock());
        for (int i = 0; i < 10; i++) limiter.recordFailure("127.0.0.1");
        limiter.reset("127.0.0.1");
        assertFalse(limiter.isBlocked("127.0.0.1"));
    }

    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-12-01T00:00:00Z");
        void advance(Duration duration) { now = now.plus(duration); }
        @Override public ZoneId getZone() { return ZoneId.of("UTC"); }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }
}
