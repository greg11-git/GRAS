package com.gras.grasbackend.controller;

import com.gras.grasbackend.service.SelfRegistrationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth/registrations")
public class SelfRegistrationController {
    private final SelfRegistrationService registrations;
    private final RegistrationRequestLimiter limiter;

    public SelfRegistrationController(SelfRegistrationService registrations, RegistrationRequestLimiter limiter) {
        this.registrations = registrations;
        this.limiter = limiter;
    }

    @PostMapping
    public SelfRegistrationService.StartedRegistration start(@Valid @RequestBody StartRequest request,
            HttpServletRequest httpRequest) {
        if (!limiter.allow(httpRequest.getRemoteAddr())) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
        }
        return registrations.start(request.email());
    }

    @PostMapping("/complete")
    public SelfRegistrationService.CompletedRegistration complete(@Valid @RequestBody CompleteRequest request) {
        return registrations.complete(request.token(), request.code(), request.name(),
                request.password(), request.roomName());
    }

    public record StartRequest(@NotBlank @Email @Size(max = 150) String email) { }
    public record CompleteRequest(@NotBlank String token, @NotBlank String code,
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Size(min = 12, max = 200) String password,
            @NotBlank @Size(max = 120) String roomName) { }
}
