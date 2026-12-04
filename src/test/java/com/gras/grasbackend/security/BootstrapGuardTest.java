package com.gras.grasbackend.security;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BootstrapGuardTest {
    private static final String TOKEN = "a-setup-token-with-at-least-32-characters";

    @Test
    void cloudBootstrapRequiresConfiguredToken() {
        assertThrows(IllegalStateException.class, () -> new BootstrapGuard(true, ""));
        assertThrows(IllegalStateException.class, () -> new BootstrapGuard(true, "short"));
    }

    @Test
    void cloudBootstrapRejectsMissingOrWrongToken() {
        BootstrapGuard guard = new BootstrapGuard(true, TOKEN);
        assertThrows(ResponseStatusException.class, () -> guard.verify(null));
        assertThrows(ResponseStatusException.class, () -> guard.verify("wrong"));
        assertDoesNotThrow(() -> guard.verify(TOKEN));
    }

    @Test
    void localBootstrapKeepsItsExistingFlow() {
        assertDoesNotThrow(() -> new BootstrapGuard(false, "").verify(null));
    }
}
