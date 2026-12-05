package com.gras.grasbackend.service;

import com.gras.grasbackend.entity.Room;
import com.gras.grasbackend.repository.RoomRepository;
import com.gras.grasbackend.security.PlatformAccessService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.gras.grasbackend.service.PlatformOverviewService.RoomListing;

@Service
public class PlatformRoomService {
    private final PlatformAccessService access;
    private final RoomRepository rooms;
    private final AuditLogService audit;

    public PlatformRoomService(PlatformAccessService access, RoomRepository rooms, AuditLogService audit) {
        this.access = access;
        this.rooms = rooms;
        this.audit = audit;
    }

    @Transactional
    public RoomListing create(String actorEmail, String suppliedName) {
        access.requirePlatformAdmin(actorEmail);
        String name = suppliedName == null ? "" : suppliedName.strip();
        if (name.isEmpty() || name.length() > 120) {
            throw new IllegalArgumentException("Le nom de la salle doit contenir entre 1 et 120 caractères");
        }
        Room room = new Room();
        room.setName(name);
        room.setStatus("PENDING");
        Room saved = rooms.save(room);
        audit.record(actorEmail, saved.getId(), "ROOM_CREATED", "ROOM", saved.getId(), null, "PENDING");
        return new RoomListing(saved.getId(), saved.getName(), saved.getStatus(), saved.getCreatedAt(), null, null);
    }
}
