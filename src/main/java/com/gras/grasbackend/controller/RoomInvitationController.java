package com.gras.grasbackend.controller;

import com.gras.grasbackend.service.RoomInvitationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class RoomInvitationController {
    private final RoomInvitationService invitations;

    public RoomInvitationController(RoomInvitationService invitations) {
        this.invitations = invitations;
    }

    @PostMapping("/platform/rooms/{roomId}/invitations")
    public ResponseEntity<RoomInvitationService.IssuedInvitation> inviteOwner(
            Authentication authentication, @PathVariable Long roomId,
            @Valid @RequestBody EmailRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                invitations.issue(authentication.getName(), roomId, request.email(), "OWNER"));
    }

    @PostMapping("/users/invitations")
    public ResponseEntity<RoomInvitationService.IssuedInvitation> inviteTeam(
            Authentication authentication, @RequestHeader("X-GRAS-Room-ID") Long roomId,
            @Valid @RequestBody TeamInvitationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
                invitations.issue(authentication.getName(), roomId, request.email(), request.role()));
    }

    @PostMapping("/auth/invitations/accept")
    public RoomInvitationService.AcceptedInvitation accept(@Valid @RequestBody AcceptRequest request) {
        return invitations.accept(request.token(), request.code(), request.name(), request.password());
    }

    public record EmailRequest(@NotBlank @Email @Size(max = 150) String email) {}
    public record TeamInvitationRequest(@NotBlank @Email @Size(max = 150) String email,
                                        @NotBlank String role) {}
    public record AcceptRequest(@NotBlank String token, @NotBlank String code,
                                @NotBlank @Size(max = 100) String name,
                                @NotBlank String password) {}
}
