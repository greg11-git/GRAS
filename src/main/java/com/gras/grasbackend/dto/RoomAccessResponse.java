package com.gras.grasbackend.dto;

import com.gras.grasbackend.security.RoomPermission;
import java.util.Set;

public record RoomAccessResponse(Long id, String name, String status,
        String role, Set<RoomPermission> permissions) {
}
