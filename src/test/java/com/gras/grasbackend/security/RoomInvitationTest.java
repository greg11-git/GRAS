package com.gras.grasbackend.security;

import com.gras.grasbackend.entity.Room;
import com.gras.grasbackend.entity.RoomInvitation;
import com.gras.grasbackend.entity.User;
import com.gras.grasbackend.repository.RoomInvitationRepository;
import com.gras.grasbackend.repository.RoomMembershipRepository;
import com.gras.grasbackend.repository.RoomRepository;
import com.gras.grasbackend.repository.RoleRepository;
import com.gras.grasbackend.repository.UserRepository;
import com.gras.grasbackend.service.AuditLogService;
import com.gras.grasbackend.service.RoomInvitationService;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RoomInvitationTest {
    private final PlatformAccessService platform = mock(PlatformAccessService.class);
    private final RoomAccessService roomAccess = mock(RoomAccessService.class);
    private final RoomRepository rooms = mock(RoomRepository.class);
    private final RoomInvitationRepository invitations = mock(RoomInvitationRepository.class);
    private final RoomMembershipRepository memberships = mock(RoomMembershipRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final RoleRepository roles = mock(RoleRepository.class);
    private final AuditLogService audit = mock(AuditLogService.class);
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder(4);
    private final RoomInvitationService service = new RoomInvitationService(platform, roomAccess, rooms,
            invitations, memberships, users, roles, passwords, audit);

    @Test
    void onlyPlatformAdminCanInviteOwner() {
        doThrow(new AccessDeniedException("denied")).when(platform).requirePlatformAdmin("staff@example.test");
        assertThrows(AccessDeniedException.class, () -> service.issue(
                "staff@example.test", 7L, "owner@example.test", "OWNER"));
        verifyNoInteractions(rooms, invitations, memberships);
    }

    @Test
    void invitationIsBoundToEmailRoomAndRoleWithoutStoringClearCode() {
        Room room = new Room();
        room.setId(7L);
        room.setStatus("PENDING");
        when(rooms.findById(7L)).thenReturn(Optional.of(room));
        when(invitations.save(any())).thenAnswer(call -> {
            RoomInvitation invite = call.getArgument(0);
            invite.setId(19L);
            return invite;
        });

        var issued = service.issue("platform@example.test", 7L, "  OWNER@Example.Test ", "OWNER");

        assertEquals("owner@example.test", issued.email());
        assertEquals("OWNER", issued.role());
        assertEquals(4, issued.code().length());
        assertTrue(issued.token().length() >= 32);
        verify(invitations).save(argThat(invite -> invite.getRoom().getId() == 7L
                && invite.getEmail().equals("owner@example.test")
                && invite.getRole().equals("OWNER")
                && !invite.getCodeHash().equals(issued.code())
                && !invite.getTokenHash().equals(issued.token())));
    }

    @Test
    void expiredInvitationCannotCreateAccount() {
        RoomInvitation invite = new RoomInvitation();
        invite.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        when(invitations.findByTokenHashForUpdate(any())).thenReturn(Optional.of(invite));
        assertThrows(IllegalStateException.class, () -> service.accept("a".repeat(43), "1234", "Owner", "long-password"));
        verify(users, never()).save(any(User.class));
    }

    @Test
    void wrongCodeConsumesOneOfFiveAttempts() {
        RoomInvitation invite = new RoomInvitation();
        invite.setCodeHash(passwords.encode("1234"));
        invite.setExpiresAt(LocalDateTime.now().plusHours(1));
        when(invitations.findByTokenHashForUpdate(any())).thenReturn(Optional.of(invite));

        assertThrows(RoomInvitationService.InvalidInvitationCodeException.class,
                () -> service.accept("a".repeat(43), "9999", "Owner", "long-password"));
        assertEquals(1, invite.getAttemptCount());
        verify(invitations).save(invite);
        verify(users, never()).save(any(User.class));
    }

    @Test
    void existingAccountRequiresItsPasswordAndConsumesAnAttemptOnFailure() {
        Room room = new Room();
        room.setId(7L);
        room.setStatus("ACTIVE");
        RoomInvitation invite = new RoomInvitation();
        invite.setRoom(room);
        invite.setEmail("member@example.test");
        invite.setRole("EMPLOYEE");
        invite.setCodeHash(passwords.encode("1234"));
        invite.setExpiresAt(LocalDateTime.now().plusHours(1));
        User existing = new User();
        existing.setEmail("member@example.test");
        existing.setPassword(passwords.encode("correct-password"));
        existing.setActif(1F);
        when(invitations.findByTokenHashForUpdate(any())).thenReturn(Optional.of(invite));
        when(users.findByEmailIgnoreCase("member@example.test")).thenReturn(Optional.of(existing));

        assertThrows(RoomInvitationService.InvalidInvitationCodeException.class,
                () -> service.accept("a".repeat(43), "1234", "Member", "wrong-password"));
        assertEquals(1, invite.getAttemptCount());
        verify(memberships, never()).save(any());
    }
}
