package com.gras.grasbackend.controller;

import com.gras.grasbackend.entity.AuditEvent;
import com.gras.grasbackend.repository.AuditEventRepository;
import com.gras.grasbackend.security.PlatformAccessService;
import com.gras.grasbackend.security.RoomAccessService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/audit")
public class AuditController {
    private final AuditEventRepository events;
    private final RoomAccessService roomAccess;
    private final PlatformAccessService platformAccess;

    public AuditController(AuditEventRepository events, RoomAccessService roomAccess,
                           PlatformAccessService platformAccess) {
        this.events = events;
        this.roomAccess = roomAccess;
        this.platformAccess = platformAccess;
    }

    @GetMapping("/room")
    public List<AuditEvent> roomEvents(Authentication authentication,
                                       @RequestHeader("X-GRAS-Room-ID") Long roomId) {
        roomAccess.requireOwner(authentication.getName(), roomId);
        return events.findTop100ByRoomIdOrderByOccurredAtDesc(roomId);
    }

    @GetMapping("/platform")
    public List<AuditEvent> platformEvents(Authentication authentication) {
        platformAccess.requirePlatformAdmin(authentication.getName());
        return events.findTop100ByOrderByOccurredAtDesc();
    }
}
