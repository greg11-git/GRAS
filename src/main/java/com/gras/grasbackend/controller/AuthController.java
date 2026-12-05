package com.gras.grasbackend.controller;

import com.gras.grasbackend.dto.AuthResponse;
import com.gras.grasbackend.dto.AuthenticatedUserResponse;
import com.gras.grasbackend.dto.BootstrapRequest;
import com.gras.grasbackend.dto.LoginRequest;
import com.gras.grasbackend.service.AuthService;
import com.gras.grasbackend.security.LoginAttemptLimiter;
import com.gras.grasbackend.security.RoomAccessService;
import com.gras.grasbackend.dto.RoomAccessResponse;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.Authentication;
import java.util.List;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final LoginAttemptLimiter loginAttemptLimiter;
    private final RoomAccessService roomAccess;

    public AuthController(AuthService authService, LoginAttemptLimiter loginAttemptLimiter,
            RoomAccessService roomAccess) {
        this.authService = authService;
        this.loginAttemptLimiter = loginAttemptLimiter;
        this.roomAccess = roomAccess;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        String address = httpRequest.getRemoteAddr();
        if (loginAttemptLimiter.isBlocked(address)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Trop de tentatives. Réessayez dans 15 minutes.");
        }
        try {
            AuthResponse response = authService.login(request);
            loginAttemptLimiter.reset(address);
            return ResponseEntity.ok(response);
        } catch (BadCredentialsException exception) {
            loginAttemptLimiter.recordFailure(address);
            throw exception;
        }
    }

    @PostMapping("/bootstrap")
    public ResponseEntity<AuthResponse> bootstrap(@Valid @RequestBody BootstrapRequest request) {
        return ResponseEntity.ok(authService.bootstrapFirstAdmin(request));
    }

    @GetMapping("/me")
    public ResponseEntity<AuthenticatedUserResponse> currentUser(@AuthenticationPrincipal String email) {
        return ResponseEntity.ok(authService.getCurrentUser(email));
    }

    @GetMapping("/rooms")
    public List<RoomAccessResponse> rooms(Authentication authentication) {
        return roomAccess.listRooms(authentication.getName());
    }
}
