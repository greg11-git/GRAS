package com.gras.grasbackend.security;

import com.gras.grasbackend.dto.BootstrapRequest;
import com.gras.grasbackend.entity.PlatformAdmin;
import com.gras.grasbackend.entity.Role;
import com.gras.grasbackend.entity.User;
import com.gras.grasbackend.repository.PlatformAdminRepository;
import com.gras.grasbackend.repository.RoleRepository;
import com.gras.grasbackend.repository.UserRepository;
import com.gras.grasbackend.service.AuthService;
import com.gras.grasbackend.service.JwtTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PlatformBootstrapTest {
    @Test
    void firstAccountIsRegisteredAsPlatformAdministrator() {
        UserRepository users = mock(UserRepository.class);
        RoleRepository roles = mock(RoleRepository.class);
        PlatformAdminRepository admins = mock(PlatformAdminRepository.class);
        PasswordEncoder passwords = mock(PasswordEncoder.class);
        JwtTokenService tokens = mock(JwtTokenService.class);
        BootstrapGuard guard = mock(BootstrapGuard.class);
        when(users.count()).thenReturn(0L);
        when(roles.findByNomIgnoreCase("ADMIN")).thenReturn(Optional.of(new Role("ADMIN", "Administrateur")));
        when(passwords.encode("safe-password-123")).thenReturn("hashed");
        when(users.save(any(User.class))).thenAnswer(call -> call.getArgument(0));
        when(tokens.createToken("owner@example.test")).thenReturn("jwt");

        AuthService auth = new AuthService(users, roles, admins, passwords, tokens, guard);
        var response = auth.bootstrapFirstAdmin(new BootstrapRequest(
                "Propriétaire", "OWNER@example.test", "safe-password-123", "setup-token"));

        assertEquals("jwt", response.accessToken());
        verify(guard).verify("setup-token");
        verify(admins).save(argThat(admin -> admin.getUser() != null
                && "owner@example.test".equals(admin.getUser().getEmail())));
    }
}
