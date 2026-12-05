package com.gras.grasbackend.service;

import com.gras.grasbackend.entity.Room;
import com.gras.grasbackend.entity.RoomMembership;
import com.gras.grasbackend.repository.PaymentTransactionRepository;
import com.gras.grasbackend.repository.RoomMembershipRepository;
import com.gras.grasbackend.repository.RoomRepository;
import com.gras.grasbackend.repository.SessionRepository;
import com.gras.grasbackend.security.PlatformAccessService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class PlatformOverviewService {
    private final PlatformAccessService access;
    private final RoomRepository rooms;
    private final RoomMembershipRepository memberships;
    private final SessionRepository sessions;
    private final PaymentTransactionRepository payments;

    public PlatformOverviewService(PlatformAccessService access, RoomRepository rooms,
            RoomMembershipRepository memberships, SessionRepository sessions,
            PaymentTransactionRepository payments) {
        this.access = access;
        this.rooms = rooms;
        this.memberships = memberships;
        this.sessions = sessions;
        this.payments = payments;
    }

    @Transactional(readOnly = true)
    public PlatformSummary summary(String email) {
        access.requirePlatformAdmin(email);
        List<Room> all = rooms.findAll();
        BigDecimal declared = payments.sumAllPaid();
        return new PlatformSummary(all.size(), all.stream().filter(room -> "ACTIVE".equals(room.getStatus())).count(),
                all.stream().filter(room -> "SUSPENDED".equals(room.getStatus())).count(),
                sessions.count(), declared == null ? BigDecimal.ZERO : declared);
    }

    @Transactional(readOnly = true)
    public List<RoomListing> listRooms(String email) {
        access.requirePlatformAdmin(email);
        return rooms.findAll().stream().map(room -> {
            RoomMembership owner = memberships.findAllByRoom_Id(room.getId()).stream()
                    .filter(member -> "OWNER".equals(member.getRole()))
                    .findFirst().orElse(null);
            return new RoomListing(room.getId(), room.getName(), room.getStatus(), room.getCreatedAt(),
                    owner == null ? null : owner.getUser().getNom(),
                    owner == null ? null : owner.getUser().getEmail());
        }).toList();
    }

    public record PlatformSummary(long totalRooms, long activeRooms, long suspendedRooms,
                                  long totalSessions, BigDecimal declaredRoomReceipts) {}

    public record RoomListing(Long id, String name, String status, LocalDateTime createdAt,
                              String ownerName, String ownerEmail) {}
}
