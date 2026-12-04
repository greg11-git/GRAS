package com.gras.grasbackend.controller;

import com.gras.grasbackend.entity.Session;
import com.gras.grasbackend.entity.SessionEvent;
import com.gras.grasbackend.service.SessionEventService;
import com.gras.grasbackend.service.SessionService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.access.prepost.PreAuthorize;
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
    public List<Session> getAllSessions() {
        return sessionService.getAllSessions();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Session> getSessionById(@PathVariable Long id) {
        return sessionService.getSessionById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/events")
    public ResponseEntity<List<SessionEvent>> getSessionEvents(@PathVariable Long id) {
        if (sessionService.getSessionById(id).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(sessionEventService.getBySessionId(id));
    }

    @PostMapping
    public Session createSession(@RequestBody Session session, @AuthenticationPrincipal String actorEmail) {
        return sessionService.createSession(session, actorEmail);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteSession(@PathVariable Long id) {
        sessionService.deleteSession(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<Session> startSession(@PathVariable Long id) {

        return ResponseEntity.ok(sessionService.startSession(id));
    }

    @PostMapping("/{id}/pause")
    public ResponseEntity<Session> pauseSession(@PathVariable Long id) {

        return ResponseEntity.ok(
                sessionService.pauseSession(id)
        );
    }

    @PostMapping("/{id}/resume")
    public ResponseEntity<Session> resumeSession(@PathVariable Long id) {

        return ResponseEntity.ok(
                sessionService.resumeSession(id)
        );
    }

    @PostMapping("/{id}/add-time")
    public ResponseEntity<Session> addTime(
            @PathVariable Long id,
            @RequestParam int minutes) {

        return ResponseEntity.ok(
                sessionService.addTime(id, minutes)
        );
    }


    @PostMapping("/{id}/stop")
    public ResponseEntity<Session> stopSession(@PathVariable Long id) {

        return ResponseEntity.ok(
                sessionService.stopSession(id)
        );
    }

    @PostMapping("/{id}/check-expiration")
    public ResponseEntity<Session> checkSessionExpiration(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                sessionService.checkSessionExpiration(id)
        );
    }
}
