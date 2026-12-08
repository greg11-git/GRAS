package com.gras.grasbackend.service;

import com.gras.grasbackend.entity.*;
import com.gras.grasbackend.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class SelfRegistrationService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final PendingRegistrationRepository pending;
    private final UserRepository users;
    private final RoomRepository rooms;
    private final RoomMembershipRepository memberships;
    private final RoleRepository roles;
    private final PasswordEncoder passwords;
    private final RegistrationMailer mailer;
    private final AuditLogService audit;

    public SelfRegistrationService(PendingRegistrationRepository pending, UserRepository users,
            RoomRepository rooms, RoomMembershipRepository memberships, RoleRepository roles,
            PasswordEncoder passwords, RegistrationMailer mailer, AuditLogService audit) {
        this.pending = pending;
        this.users = users;
        this.rooms = rooms;
        this.memberships = memberships;
        this.roles = roles;
        this.passwords = passwords;
        this.mailer = mailer;
        this.audit = audit;
    }

    @Transactional
    public StartedRegistration start(String suppliedEmail) {
        String email = normalizeEmail(suppliedEmail);
        String token = newToken();
        LocalDateTime now = LocalDateTime.now();
        if (users.findByEmailIgnoreCase(email).isPresent()) {
            return new StartedRegistration(email, token);
        }
        PendingRegistration row = pending.findByEmailForUpdate(email).orElseGet(PendingRegistration::new);
        if (row.getWindowStartedAt() == null || !row.getWindowStartedAt().isAfter(now.minusDays(1))) {
            row.setWindowStartedAt(now);
            row.setRequestCount(0);
        }
        if (row.getRequestCount() >= 5) {
            throw new IllegalStateException("Trop de codes demandés. Réessayez demain.");
        }
        if (row.getCreatedAt().isAfter(now.minusMinutes(1)) && row.getTokenHash() != null) {
            throw new IllegalStateException("Attendez une minute avant de demander un nouveau code");
        }
        String code = String.format(Locale.ROOT, "%04d", RANDOM.nextInt(10_000));
        row.setEmail(email);
        row.setTokenHash(sha256(token));
        row.setCodeHash(passwords.encode(code));
        row.setAttemptCount(0);
        row.setRequestCount(row.getRequestCount() + 1);
        row.setExpiresAt(now.plusMinutes(10));
        row.setConsumedAt(null);
        row.setCreatedAt(now);
        pending.save(row);
        mailer.sendCode(email, code);
        return new StartedRegistration(email, token);
    }

    @Transactional(noRollbackFor = InvalidRegistrationCodeException.class)
    public CompletedRegistration complete(String token, String code, String suppliedName,
            String password, String suppliedRoomName) {
        if (token == null || !token.matches("[A-Za-z0-9_-]{40,100}")) {
            throw new IllegalArgumentException("Inscription invalide");
        }
        PendingRegistration row = pending.findByTokenHashForUpdate(sha256(token))
                .orElseThrow(() -> new IllegalArgumentException("Inscription invalide"));
        LocalDateTime now = LocalDateTime.now();
        if (row.getConsumedAt() != null || row.getAttemptCount() >= 5
                || !row.getExpiresAt().isAfter(now)) {
            throw new IllegalStateException("Le code est expiré ou déjà utilisé. Recommencez l'inscription.");
        }
        if (code == null || !code.matches("[0-9]{4}") || !passwords.matches(code, row.getCodeHash())) {
            row.setAttemptCount(row.getAttemptCount() + 1);
            pending.save(row);
            throw new InvalidRegistrationCodeException();
        }
        if (suppliedName == null || suppliedName.isBlank() || suppliedName.length() > 100
                || suppliedRoomName == null || suppliedRoomName.isBlank() || suppliedRoomName.length() > 120
                || password == null || password.length() < 12 || password.length() > 200) {
            throw new IllegalArgumentException("Vérifiez le nom, la salle et le mot de passe (12 à 200 caractères)");
        }
        if (users.findByEmailIgnoreCase(row.getEmail()).isPresent()) {
            throw new IllegalStateException("Ce compte existe déjà. Connectez-vous.");
        }
        User user = new User();
        user.setEmail(row.getEmail());
        user.setNom(suppliedName.strip());
        user.setPassword(passwords.encode(password));
        user.setRole(roles.findByNomIgnoreCase("USER")
                .orElseGet(() -> roles.save(new Role("USER", "Utilisateur de salle"))));
        user.setActif(1F);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        user = users.save(user);

        Room room = new Room();
        room.setName(suppliedRoomName.strip());
        room.setStatus("ACTIVE");
        room.setTrialEndsAt(now.plusDays(14));
        room = rooms.save(room);

        RoomMembership membership = new RoomMembership();
        membership.setUser(user);
        membership.setRoom(room);
        membership.setRole("OWNER");
        memberships.save(membership);
        row.setConsumedAt(now);
        pending.save(row);
        audit.record(user.getEmail(), room.getId(), "ROOM_SELF_REGISTERED", "ROOM", room.getId(), null, room.getName());
        return new CompletedRegistration(user.getEmail(), room.getId());
    }

    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void removeOldChallenges() {
        pending.deleteExpiredBefore(LocalDateTime.now().minusDays(1));
    }

    private static String normalizeEmail(String supplied) {
        if (supplied == null) throw new IllegalArgumentException("Adresse e-mail invalide");
        String email = supplied.strip().toLowerCase(Locale.ROOT);
        if (email.length() > 150 || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw new IllegalArgumentException("Adresse e-mail invalide");
        }
        return email;
    }

    private static String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    public record StartedRegistration(String email, String token) { }
    public record CompletedRegistration(String email, Long roomId) { }
    public static class InvalidRegistrationCodeException extends RuntimeException { }
}
