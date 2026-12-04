package com.gras.grasbackend.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Component
public class BootstrapGuard {

    private final boolean required;
    private final byte[] expectedToken;

    public BootstrapGuard(
            @Value("${gras.bootstrap.require-token:false}") boolean required,
            @Value("${gras.bootstrap.token:}") String token) {
        if (required && (token == null || token.length() < 32)) {
            throw new IllegalStateException("GRAS_BOOTSTRAP_TOKEN must contain at least 32 characters");
        }
        this.required = required;
        this.expectedToken = token == null ? new byte[0] : token.getBytes(StandardCharsets.UTF_8);
    }

    public void verify(String suppliedToken) {
        if (!required) {
            return;
        }
        if (suppliedToken == null || !MessageDigest.isEqual(
                expectedToken, suppliedToken.getBytes(StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Code d'installation invalide");
        }
    }
}
