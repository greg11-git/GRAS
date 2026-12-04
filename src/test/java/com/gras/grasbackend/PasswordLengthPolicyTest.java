package com.gras.grasbackend;

import com.gras.grasbackend.dto.BootstrapRequest;
import com.gras.grasbackend.entity.Role;
import com.gras.grasbackend.entity.User;
import com.gras.grasbackend.repository.RoleRepository;
import com.gras.grasbackend.repository.UserRepository;
import com.gras.grasbackend.service.UserService;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PasswordLengthPolicyTest {

    @Test
    void bootstrapAcceptsEightCharacterPassword() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            BootstrapRequest request = new BootstrapRequest("Example", "admin@example.invalid", "example8", null);

            assertTrue(validator.validate(request).isEmpty());
        }
    }

    @Test
    void adminPasswordCanBeUpdatedWithEightCharacters() {
        UserRepository users = mock(UserRepository.class);
        RoleRepository roles = mock(RoleRepository.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        Role adminRole = new Role("ADMIN", "Administrateur");
        adminRole.setId(1L);
        User existing = new User();
        existing.setId(1L);
        existing.setNom("Amin");
        existing.setEmail("admin@example.invalid");
        existing.setRole(adminRole);
        existing.setActif(1F);
        User changes = new User();
        changes.setNom("Amin");
        changes.setEmail("admin@example.invalid");
        changes.setRole(adminRole);
        changes.setPassword("example8");

        when(users.findById(1L)).thenReturn(Optional.of(existing));
        when(users.findByEmailIgnoreCase("admin@example.invalid")).thenReturn(Optional.of(existing));
        when(roles.findById(1L)).thenReturn(Optional.of(adminRole));
        when(encoder.encode("example8")).thenReturn("hashed-example8");
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User updated = new UserService(users, roles, encoder).updateUser(1L, changes);

        assertEquals("hashed-example8", updated.getPassword());
    }
}
