package com.gras.grasbackend.service;

import com.gras.grasbackend.dto.AuthResponse;
import com.gras.grasbackend.dto.AuthenticatedUserResponse;
import com.gras.grasbackend.dto.BootstrapRequest;
import com.gras.grasbackend.dto.LoginRequest;
import com.gras.grasbackend.entity.Role;
import com.gras.grasbackend.entity.PlatformAdmin;
import com.gras.grasbackend.entity.User;
import com.gras.grasbackend.exception.ResourceNotFoundException;
import com.gras.grasbackend.repository.RoleRepository;
import com.gras.grasbackend.repository.PlatformAdminRepository;
import com.gras.grasbackend.repository.UserRepository;
import com.gras.grasbackend.security.BootstrapGuard;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class AuthService {

    private static final Object BOOTSTRAP_LOCK = new Object();

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PlatformAdminRepository platformAdmins;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final BootstrapGuard bootstrapGuard;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PlatformAdminRepository platformAdmins,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            BootstrapGuard bootstrapGuard) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.platformAdmins = platformAdmins;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.bootstrapGuard = bootstrapGuard;
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String email = normalizeEmail(request.email());
        User user = userRepository.findByEmailIgnoreCase(email)
                .filter(this::isActive)
                .orElseThrow(() -> new org.springframework.security.authentication.BadCredentialsException(
                        "Identifiants invalides"));

        String storedPassword = user.getPassword();
        if (storedPassword == null || !matchesAndUpgrade(user, request.password())) {
            throw new org.springframework.security.authentication.BadCredentialsException("Identifiants invalides");
        }

        return createResponse(user.getEmail());
    }

    @Transactional(readOnly = true)
    public AuthenticatedUserResponse getCurrentUser(String email) {
        User user = userRepository.findWithRoleByEmailIgnoreCase(email)
                .filter(this::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur connecté introuvable"));
        String role = user.getRole() == null ? "USER" : user.getRole().getNom();
        return new AuthenticatedUserResponse(user.getId(), user.getNom(), user.getEmail(), role);
    }

    @Transactional
    public AuthResponse bootstrapFirstAdmin(BootstrapRequest request) {
        bootstrapGuard.verify(request.setupToken());
        synchronized (BOOTSTRAP_LOCK) {
            if (userRepository.count() > 0) {
                throw new IllegalStateException("Le compte administrateur initial existe déjà");
            }

            Role adminRole = roleRepository.findByNomIgnoreCase("ADMIN")
                    .orElseGet(() -> roleRepository.save(new Role("ADMIN", "Administrateur GRAS")));
            LocalDateTime now = LocalDateTime.now();
            User user = new User();
            user.setNom(request.nom().strip());
            user.setEmail(normalizeEmail(request.email()));
            user.setPassword(passwordEncoder.encode(request.password()));
            user.setRole(adminRole);
            user.setActif(1F);
            user.setCreatedAt(now);
            user.setUpdatedAt(now);
            User saved = userRepository.save(user);
            PlatformAdmin platformAdmin = new PlatformAdmin();
            platformAdmin.setUser(saved);
            platformAdmins.save(platformAdmin);
            return createResponse(saved.getEmail());
        }
    }

    private boolean matchesAndUpgrade(User user, String rawPassword) {
        String storedPassword = user.getPassword();
        if (isBcryptHash(storedPassword)) {
            return passwordEncoder.matches(rawPassword, storedPassword);
        }

        boolean matched = MessageDigest.isEqual(
                storedPassword.getBytes(StandardCharsets.UTF_8),
                rawPassword.getBytes(StandardCharsets.UTF_8));
        if (matched) {
            user.setPassword(passwordEncoder.encode(rawPassword));
            user.setUpdatedAt(LocalDateTime.now());
            userRepository.save(user);
        }
        return matched;
    }

    private boolean isBcryptHash(String value) {
        return value.startsWith("$2a$") || value.startsWith("$2b$") || value.startsWith("$2y$");
    }

    private boolean isActive(User user) {
        return user.getActif() == null || user.getActif() > 0;
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("L'adresse e-mail est obligatoire");
        }
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private AuthResponse createResponse(String email) {
        return new AuthResponse(jwtTokenService.createToken(email), "Bearer", jwtTokenService.getExpirationSeconds());
    }
}
