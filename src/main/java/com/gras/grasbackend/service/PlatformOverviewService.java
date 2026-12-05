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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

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
        BigDecimal declared = payments.sumAllPaid();
        return new PlatformSummary(rooms.count(), rooms.countByStatus("ACTIVE"),
                rooms.countByStatus("SUSPENDED"),
                sessions.count(), declared == null ? BigDecimal.ZERO : declared);
    }

    @Transactional(readOnly = true)
    public RoomPage listRooms(String email, int page) {
        access.requirePlatformAdmin(email);
        if (page < 0 || page > 10000) {
            throw new IllegalArgumentException("Numéro de page invalide");
        }
        Page<Room> selected = rooms.findAll(PageRequest.of(page, 50, Sort.by(Sort.Direction.DESC, "id")));
        List<Long> ids = selected.getContent().stream().map(Room::getId).toList();
        Map<Long, RoomMembership> owners = ids.isEmpty() ? Map.of() :
                memberships.findAllByRoom_IdInAndRole(ids, "OWNER").stream()
                        .collect(Collectors.toMap(member -> member.getRoom().getId(), Function.identity(),
                                (first, ignored) -> first));
        List<RoomListing> items = selected.getContent().stream().map(room -> {
            RoomMembership owner = owners.get(room.getId());
            return new RoomListing(room.getId(), room.getName(), room.getStatus(), room.getCreatedAt(),
                    owner == null ? null : owner.getUser().getNom(),
                    owner == null ? null : owner.getUser().getEmail());
        }).toList();
        return new RoomPage(items, page, selected.getTotalPages());
    }

    public record PlatformSummary(long totalRooms, long activeRooms, long suspendedRooms,
                                  long totalSessions, BigDecimal declaredRoomReceipts) {}

    public record RoomListing(Long id, String name, String status, LocalDateTime createdAt,
                              String ownerName, String ownerEmail) {}
    public record RoomPage(List<RoomListing> items, int page, int totalPages) {}
}
