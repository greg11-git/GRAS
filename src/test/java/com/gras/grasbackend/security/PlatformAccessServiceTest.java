package com.gras.grasbackend.security;

import com.gras.grasbackend.repository.PlatformAdminRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlatformAccessServiceTest {
    private final PlatformAdminRepository admins = mock(PlatformAdminRepository.class);
    private final PlatformAccessService access = new PlatformAccessService(admins);

    @Test
    void roomOwnerDoesNotInheritPlatformAccess() {
        when(admins.existsByUser_EmailIgnoreCase("owner@example.test")).thenReturn(false);
        assertThrows(AccessDeniedException.class, () -> access.requirePlatformAdmin("owner@example.test"));
    }

    @Test
    void explicitlyRegisteredPlatformAdminHasAccess() {
        when(admins.existsByUser_EmailIgnoreCase("platform@example.test")).thenReturn(true);
        assertDoesNotThrow(() -> access.requirePlatformAdmin("platform@example.test"));
    }
}
