package com.gras.grasbackend.controller;

import com.gras.grasbackend.entity.Session;
import com.gras.grasbackend.entity.SessionEvent;
import com.gras.grasbackend.service.SessionEventService;
import com.gras.grasbackend.service.SessionService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@RestController
@RequestMapping("/api/sessions")
public class SessionController {

    private final SessionService sessionService;
    private final SessionEventService sessionEventService;

    public SessionController(SessionService sessionService, SessionEventService sessionEventService) {
        this.sessionService = sessionService;
        this.sessionEventService = sessionEventService;
    }

    @GetMapping
    public List<Session> getAllSessions(@RequestHeader("X-GRAS-Room-ID") Long roomId,
            Authentication authentication) {
        return sessionService.getAllSessions(roomId, authentication.getName());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Session> getSessionById(@PathVariable Long id,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, Authentication authentication) {
        return sessionService.getSessionById(id, roomId, authentication.getName())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/events")
    public ResponseEntity<List<SessionEvent>> getSessionEvents(@PathVariable Long id,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, Authentication authentication) {
        if (sessionService.getSessionById(id, roomId, authentication.getName()).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(sessionEventService.getBySessionId(id, roomId));
    }

    @PostMapping
    public Session createSession(@RequestBody Session session,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, Authentication authentication) {
        return sessionService.createSession(session, roomId, authentication.getName());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSession(@PathVariable Long id,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, Authentication authentication) {
        sessionService.deleteSession(id, roomId, authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<Session> startSession(@PathVariable Long id,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, Authentication authentication) {

        return ResponseEntity.ok(sessionService.startSession(id, roomId, authentication.getName()));
    }

    @PostMapping("/{id}/pause")
    public ResponseEntity<Session> pauseSession(@PathVariable Long id,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, Authentication authentication) {

        return ResponseEntity.ok(
                sessionService.pauseSession(id, roomId, authentication.getName())
        );
    }

    @PostMapping("/{id}/resume")
    public ResponseEntity<Session> resumeSession(@PathVariable Long id,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, Authentication authentication) {

        return ResponseEntity.ok(
                sessionService.resumeSession(id, roomId, authentication.getName())
        );
    }

    @PostMapping("/{id}/add-time")
    public ResponseEntity<Session> addTime(
            @PathVariable Long id,
            @RequestParam int minutes,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, Authentication authentication) {

        return ResponseEntity.ok(
                sessionService.addTime(id, minutes, roomId, authentication.getName())
        );
    }


    @PostMapping("/{id}/stop")
    public ResponseEntity<Session> stopSession(@PathVariable Long id,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, Authentication authentication) {

        return ResponseEntity.ok(
                sessionService.stopSession(id, roomId, authentication.getName())
        );
    }

    @PostMapping("/{id}/check-expiration")
    public ResponseEntity<Session> checkSessionExpiration(
            @PathVariable Long id,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, Authentication authentication) {

        return ResponseEntity.ok(
                sessionService.checkSessionExpiration(id, roomId, authentication.getName())
        );
    }
}
