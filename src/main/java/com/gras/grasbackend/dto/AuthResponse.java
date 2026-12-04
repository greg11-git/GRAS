package com.gras.grasbackend.dto;

public record AuthResponse(String accessToken, String tokenType, long expiresIn) {
}
