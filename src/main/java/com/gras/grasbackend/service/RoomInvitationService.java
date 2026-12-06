package com.gras.grasbackend.service;

import com.gras.grasbackend.entity.*;
import com.gras.grasbackend.repository.*;
import com.gras.grasbackend.security.PlatformAccessService;
import com.gras.grasbackend.security.RoomAccessService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;

@Service
public class RoomInvitationService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final PlatformAccessService platform;
    private final RoomAccessService roomAccess;
    private final RoomRepository rooms;
    private final RoomInvitationRepository invitations;
    private final RoomMembershipRepository memberships;
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwords;
    private final AuditLogService audit;

    public RoomInvitationService(PlatformAccessService platform, RoomAccessService roomAccess,
            RoomRepository rooms, RoomInvitationRepository invitations,
            RoomMembershipRepository memberships, UserRepository users, RoleRepository roles,
            PasswordEncoder passwords, AuditLogService audit) {
        this.platform = platform;
        this.roomAccess = roomAccess;
        this.rooms = rooms;
        this.invitations = invitations;
        this.memberships = memberships;
        this.users = users;
        this.roles = roles;
        this.passwords = passwords;
        this.audit = audit;
    }

    @Transactional
    public IssuedInvitation issue(String actorEmail, Long roomId, String suppliedEmail, String role) {
        if ("OWNER".equals(role)) {
            platform.requirePlatformAdmin(actorEmail);
        } else {
            roomAccess.requireOwner(actorEmail, roomId);
            if (role == null || !Set.of("MANAGER", "EMPLOYEE").contains(role)) {
                throw new IllegalArgumentException("Rôle d'invitation invalide");
            }
        }
        Room room = rooms.findById(roomId)
                .orElseThrow(() -> new AccessDeniedException("Salle introuvable"));
        if (!Set.of("ACTIVE", "PENDING").contains(room.getStatus())) {
            throw new IllegalStateException("Cette salle ne reçoit pas d'invitations");
        }
        if ("OWNER".equals(role) && memberships.existsByRoom_IdAndRole(roomId, "OWNER")) {
            throw new IllegalStateException("Cette salle possède déjà un propriétaire");
        }
        String email = normalizeEmail(suppliedEmail);
        if (memberships.findByUser_EmailIgnoreCaseAndRoom_Id(email, roomId).isPresent()) {
            throw new IllegalStateException("Ce compte appartient déjà à la salle");
        }
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        String code = String.format(Locale.ROOT, "%04d", RANDOM.nextInt(10_000));
        RoomInvitation invitation = new RoomInvitation();
        invitation.setRoom(room);
        invitation.setEmail(email);
        invitation.setRole(role);
        invitation.setTokenHash(sha256(token));
        invitation.setCodeHash(passwords.encode(code));
        invitation.setExpiresAt(LocalDateTime.now().plusHours(24));
        RoomInvitation saved = invitations.save(invitation);
        audit.record(actorEmail, roomId, "ROOM_INVITATION_CREATED", "ROOM_INVITATION",
                saved.getId(), null, role + " / " + email);
        return new IssuedInvitation(roomId, room.getName(), email, role, token, code, saved.getExpiresAt());
    }

    @Transactional(noRollbackFor = InvalidInvitationCodeException.class)
    public AcceptedInvitation accept(String token, String code, String suppliedName, String password) {
        if (token == null || token.length() > 100 || !token.matches("[A-Za-z0-9_-]{40,100}")) {
            throw new IllegalArgumentException("Invitation invalide");
        }
        RoomInvitation invitation = invitations.findByTokenHashForUpdate(sha256(token))
                .orElseThrow(() -> new IllegalArgumentException("Invitation invalide"));
        if (invitation.getConsumedAt() != null || invitation.getAttemptCount() >= 5
                || !invitation.getExpiresAt().isAfter(LocalDateTime.now())) {
            throw new IllegalStateException("Invitation expirée ou déjà utilisée");
        }
        if (code == null || !code.matches("[0-9]{4}") || !passwords.matches(code, invitation.getCodeHash())) {
            invitation.setAttemptCount(invitation.getAttemptCount() + 1);
            invitations.save(invitation);
            throw new InvalidInvitationCodeException();
        }
        Room room = invitation.getRoom();
        if (!Set.of("ACTIVE", "PENDING").contains(room.getStatus())
                || ("OWNER".equals(invitation.getRole())
                    && memberships.existsByRoom_IdAndRole(room.getId(), "OWNER"))) {
            throw new IllegalStateException("Cette invitation n'est plus valable");
        }
        User user = users.findByEmailIgnoreCase(invitation.getEmail()).orElse(null);
        if (user == null) {
            if (password == null || password.length() < 12) {
                throw new IllegalArgumentException("Le mot de passe doit contenir au moins 12 caractères");
            }
            if (suppliedName == null || suppliedName.isBlank() || suppliedName.length() > 100) {
                throw new IllegalArgumentException("Nom invalide");
            }
            user = new User();
            user.setNom(suppliedName.strip());
            user.setEmail(invitation.getEmail());
            user.setPassword(passwords.encode(password));
            user.setRole(roles.findByNomIgnoreCase("USER")
                    .orElseGet(() -> roles.save(new Role("USER", "Utilisateur de salle"))));
            user.setActif(1F);
            user.setCreatedAt(LocalDateTime.now());
            user.setUpdatedAt(LocalDateTime.now());
            user = users.save(user);
        } else if ((user.getActif() != null && user.getActif() <= 0)
                || user.getPassword() == null || !passwords.matches(password, user.getPassword())) {
            invitation.setAttemptCount(invitation.getAttemptCount() + 1);
            invitations.save(invitation);
            throw new InvalidInvitationCodeException();
        }
        if (memberships.findByUser_EmailIgnoreCaseAndRoom_Id(user.getEmail(), room.getId()).isPresent()) {
            throw new IllegalStateException("Ce compte appartient déjà à la salle");
        }
        RoomMembership membership = new RoomMembership();
        membership.setRoom(room);
        membership.setUser(user);
        membership.setRole(invitation.getRole());
        memberships.save(membership);
        if ("OWNER".equals(invitation.getRole()) && "PENDING".equals(room.getStatus())) {
            room.setStatus("ACTIVE");
            room.setTrialEndsAt(LocalDateTime.now().plusDays(14));
            rooms.save(room);
        }
        invitation.setConsumedAt(LocalDateTime.now());
        invitations.save(invitation);
        audit.record(user.getEmail(), room.getId(), "ROOM_INVITATION_ACCEPTED", "ROOM_INVITATION",
                invitation.getId(), null, invitation.getRole());
        return new AcceptedInvitation(user.getEmail(), room.getId());
    }

    private String normalizeEmail(String supplied) {
        if (supplied == null) throw new IllegalArgumentException("Adresse e-mail invalide");
        String email = supplied.strip().toLowerCase(Locale.ROOT);
        if (email.length() > 150 || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw new IllegalArgumentException("Adresse e-mail invalide");
        }
        return email;
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    public record IssuedInvitation(Long roomId, String roomName, String email, String role,
                                   String token, String code, LocalDateTime expiresAt) {}
    public record AcceptedInvitation(String email, Long roomId) {}
    public static class InvalidInvitationCodeException extends RuntimeException {}
}
