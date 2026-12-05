package com.gras.grasbackend.security;

import com.gras.grasbackend.entity.Room;
import com.gras.grasbackend.entity.RoomMembership;
import com.gras.grasbackend.repository.RoomMembershipRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
public class RoomAccessService {
    private final RoomMembershipRepository memberships;

    public RoomAccessService(RoomMembershipRepository memberships) {
        this.memberships = memberships;
    }

    public Room requireRoom(String email, Long roomId) {
        return requireMembership(email, roomId).getRoom();
    }

    public Room requirePermission(String email, Long roomId, RoomPermission permission) {
        RoomMembership membership = requireMembership(email, roomId);
        if (!"OWNER".equals(membership.getRole())
                && (permission == null || !membership.getPermissions().contains(permission))) {
            throw new AccessDeniedException("Permission refusée");
        }
        return membership.getRoom();
    }

    private RoomMembership requireMembership(String email, Long roomId) {
        if (email == null || roomId == null) {
            throw new AccessDeniedException("Accès à la salle refusé");
        }
        RoomMembership membership = memberships.findByUser_EmailIgnoreCaseAndRoom_Id(email, roomId)
                .orElseThrow(() -> new AccessDeniedException("Accès à la salle refusé"));
        Room room = membership.getRoom();
        if (!membership.isActive() || room == null || !"ACTIVE".equals(room.getStatus())) {
            throw new AccessDeniedException("Accès à la salle refusé");
        }
        return membership;
    }
}
