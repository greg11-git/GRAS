package com.gras.grasbackend.service;

import com.gras.grasbackend.entity.Role;
import com.gras.grasbackend.entity.User;
import com.gras.grasbackend.exception.ResourceNotFoundException;
import com.gras.grasbackend.repository.RoleRepository;
import com.gras.grasbackend.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }

    @Transactional
    public User createUser(User user) {
        validateUser(user, true);
        user.setId(null);
        user.setEmail(normalizeEmail(user.getEmail()));
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setRole(resolveRole(user.getRole()));
        if (user.getActif() == null) {
            user.setActif(1F);
        }
        LocalDateTime now = LocalDateTime.now();
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        return userRepository.save(user);
    }

    @Transactional
    public User updateUser(Long id, User changes) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur introuvable"));
        validateUser(changes, false);

        String email = normalizeEmail(changes.getEmail());
        userRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> { throw new IllegalArgumentException("Cette adresse e-mail existe déjà"); });

        user.setNom(changes.getNom().strip());
        user.setEmail(email);
        user.setRole(resolveRole(changes.getRole()));
        user.setActif(changes.getActif() == null ? user.getActif() : changes.getActif());
        if (changes.getPassword() != null && !changes.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(changes.getPassword()));
        }
        user.setUpdatedAt(LocalDateTime.now());
        return userRepository.save(user);
    }

    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }

    private void validateUser(User user, boolean requirePassword) {
        if (user.getNom() == null || user.getNom().isBlank()) {
            throw new IllegalArgumentException("Le nom est obligatoire");
        }
        String email = normalizeEmail(user.getEmail());
        if (email.length() > 150 || !email.contains("@")) {
            throw new IllegalArgumentException("L'adresse e-mail est invalide");
        }
        if (requirePassword && (user.getPassword() == null || user.getPassword().length() < 8)) {
            throw new IllegalArgumentException("Le mot de passe doit contenir au moins 8 caractères");
        }
        if (!requirePassword && user.getPassword() != null && !user.getPassword().isBlank()
                && user.getPassword().length() < 8) {
            throw new IllegalArgumentException("Le mot de passe doit contenir au moins 8 caractères");
        }
        if (user.getRole() == null || user.getRole().getId() == null || user.getRole().getId() <= 0) {
            throw new IllegalArgumentException("Un rôle valide est obligatoire");
        }
    }

    private Role resolveRole(Role requestedRole) {
        if (requestedRole == null) {
            throw new IllegalArgumentException("Un rôle valide est obligatoire");
        }
        return roleRepository.findById(requestedRole.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Rôle introuvable"));
    }

    private String normalizeEmail(String email) {
        if (email == null) {
            throw new IllegalArgumentException("L'adresse e-mail est obligatoire");
        }
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
