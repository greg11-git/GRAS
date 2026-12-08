package com.gras.grasbackend.controller;

import org.springframework.stereotype.Component;
import java.time.Instant;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class RegistrationRequestLimiter {
    private final Map<String, Attempt> attempts = new LinkedHashMap<>();

    public synchronized boolean allow(String address) {
        Instant now = Instant.now();
        Attempt previous = attempts.get(address);
        if (previous == null || !now.isBefore(previous.expiresAt())) {
            if (attempts.size() >= 10_000) {
                Iterator<String> oldest = attempts.keySet().iterator();
                oldest.next();
                oldest.remove();
            }
            attempts.put(address, new Attempt(1, now.plusSeconds(900)));
            return true;
        }
        if (previous.count() >= 100) return false;
        attempts.put(address, new Attempt(previous.count() + 1, previous.expiresAt()));
        return true;
    }

    private record Attempt(int count, Instant expiresAt) { }
}
