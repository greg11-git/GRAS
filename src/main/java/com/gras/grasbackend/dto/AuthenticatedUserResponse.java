package com.gras.grasbackend.dto;

public record AuthenticatedUserResponse(Long id, String nom, String email, String role) {
}
