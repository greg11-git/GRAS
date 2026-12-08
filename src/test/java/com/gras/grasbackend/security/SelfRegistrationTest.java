package com.gras.grasbackend.security;

import com.gras.grasbackend.entity.PendingRegistration;
import com.gras.grasbackend.entity.Role;
import com.gras.grasbackend.repository.*;
import com.gras.grasbackend.service.AuditLogService;
import com.gras.grasbackend.service.RegistrationMailer;
import com.gras.grasbackend.service.SelfRegistrationService;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SelfRegistrationTest {
    private final PendingRegistrationRepository pending = mock(PendingRegistrationRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final RoomRepository rooms = mock(RoomRepository.class);
    private final RoomMembershipRepository memberships = mock(RoomMembershipRepository.class);
    private final RoleRepository roles = mock(RoleRepository.class);
    private final RegistrationMailer mailer = mock(RegistrationMailer.class);
    private final AuditLogService audit = mock(AuditLogService.class);
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder(4);
    private final SelfRegistrationService service = new SelfRegistrationService(pending, users, rooms,
            memberships, roles, passwords, mailer, audit);

    @Test
    void startingRegistrationOnlyEmailsTheCodeAndCreatesNoRoom() {
        when(pending.findByEmailForUpdate("owner@example.test")).thenReturn(Optional.empty());
        when(pending.save(any())).thenAnswer(call -> call.getArgument(0));

        var started = service.start(" OWNER@example.test ");

        assertEquals("owner@example.test", started.email());
        assertTrue(started.token().length() >= 40);
        verify(mailer).sendCode(eq("owner@example.test"), matches("[0-9]{4}"));
        verify(pending).save(argThat(row -> !row.getTokenHash().equals(started.token())
                && !row.getCodeHash().matches("[0-9]{4}")
                && row.getRequestCount() == 1
                && row.getExpiresAt().isAfter(LocalDateTime.now())));
        verifyNoInteractions(rooms, memberships);
    }

    @Test
    void verifiedCodeCreatesOwnerAndRoomOnce() {
        PendingRegistration row = new PendingRegistration();
        row.setEmail("owner@example.test");
        row.setCodeHash(passwords.encode("1234"));
        row.setExpiresAt(LocalDateTime.now().plusMinutes(10));
        when(pending.findByTokenHashForUpdate(any())).thenReturn(Optional.of(row));
        when(roles.findByNomIgnoreCase("USER")).thenReturn(Optional.of(new Role("USER", "Utilisateur")));
        when(users.save(any())).thenAnswer(call -> call.getArgument(0));
        when(rooms.save(any())).thenAnswer(call -> call.getArgument(0));

        service.complete("a".repeat(43), "1234", "Owner", "strong-password", "Ma salle");

        verify(users).save(argThat(user -> user.getEmail().equals("owner@example.test")
                && passwords.matches("strong-password", user.getPassword())
                && user.getRole().getNom().equals("USER")));
        verify(rooms).save(argThat(room -> room.getName().equals("Ma salle")
                && room.getTrialEndsAt().isAfter(LocalDateTime.now().plusDays(13))));
        verify(memberships).save(argThat(member -> member.getRole().equals("OWNER")
                && member.getUser().getEmail().equals("owner@example.test")
                && member.getRoom().getName().equals("Ma salle")));
        assertNotNull(row.getConsumedAt());
    }

    @Test
    void wrongCodeConsumesOneAttemptAndCreatesNothing() {
        PendingRegistration row = new PendingRegistration();
        row.setCodeHash(passwords.encode("1234"));
        row.setExpiresAt(LocalDateTime.now().plusMinutes(10));
        when(pending.findByTokenHashForUpdate(any())).thenReturn(Optional.of(row));

        assertThrows(SelfRegistrationService.InvalidRegistrationCodeException.class,
                () -> service.complete("a".repeat(43), "9999", "Owner", "strong-password", "Ma salle"));
        assertEquals(1, row.getAttemptCount());
        verifyNoInteractions(users, rooms, memberships);
    }

    @Test
    void expiredOrUsedCodeCannotCreateRoom() {
        PendingRegistration row = new PendingRegistration();
        row.setExpiresAt(LocalDateTime.now().minusSeconds(1));
        when(pending.findByTokenHashForUpdate(any())).thenReturn(Optional.of(row));
        assertThrows(IllegalStateException.class,
                () -> service.complete("a".repeat(43), "1234", "Owner", "strong-password", "Ma salle"));
        verifyNoInteractions(users, rooms, memberships);
    }

    @Test
    void sixthCodeRequestWithinADayIsRejected() {
        PendingRegistration row = new PendingRegistration();
        row.setWindowStartedAt(LocalDateTime.now().minusHours(1));
        row.setRequestCount(5);
        row.setCreatedAt(LocalDateTime.now().minusMinutes(5));
        row.setTokenHash("old-hash");
        when(pending.findByEmailForUpdate("owner@example.test")).thenReturn(Optional.of(row));

        assertThrows(IllegalStateException.class, () -> service.start("owner@example.test"));
        verifyNoInteractions(mailer);
    }
}
