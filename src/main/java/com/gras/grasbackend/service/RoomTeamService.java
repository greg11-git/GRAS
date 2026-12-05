package com.gras.grasbackend.service;

import com.gras.grasbackend.entity.RoomMembership;
import com.gras.grasbackend.repository.RoomMembershipRepository;
import com.gras.grasbackend.security.RoomAccessService;
import com.gras.grasbackend.security.RoomPermission;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class RoomTeamService {
    private final RoomMembershipRepository memberships;
    private final RoomAccessService access;

    public RoomTeamService(RoomMembershipRepository memberships, RoomAccessService access) {
        this.memberships = memberships;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public List<TeamMember> list(String email, Long roomId) {
        access.requireOwner(email, roomId);
        return memberships.findAllByRoom_Id(roomId).stream().map(RoomTeamService::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public TeamMember get(String email, Long roomId, Long membershipId) {
        access.requireOwner(email, roomId);
        return toResponse(findMember(roomId, membershipId));
    }

    @Transactional
    public TeamMember update(String email, Long roomId, Long membershipId, TeamUpdate update) {
        access.requireOwner(email, roomId);
        RoomMembership member = findMember(roomId, membershipId);
        if ("OWNER".equals(member.getRole()) || member.getUser().getEmail().equalsIgnoreCase(email)) {
            throw new AccessDeniedException("Le compte propriétaire ne peut pas être modifié ici");
        }
        if (update == null || update.role() == null || update.permissions() == null
                || update.active() == null || !Set.of("MANAGER", "EMPLOYEE").contains(update.role())) {
            throw new IllegalArgumentException("Rôle, statut ou permissions invalides");
        }
        if (update.permissions().contains(RoomPermission.READ_FINANCES)
                || update.permissions().contains(RoomPermission.MANAGE_USERS)) {
            throw new IllegalArgumentException("Les finances et les comptes sont réservés au propriétaire");
        }
        member.setRole(update.role());
        member.setActive(update.active());
        member.setPermissions(update.permissions());
        return toResponse(memberships.save(member));
    }

    @Transactional
    public void deactivate(String email, Long roomId, Long membershipId) {
        access.requireOwner(email, roomId);
        RoomMembership member = findMember(roomId, membershipId);
        if ("OWNER".equals(member.getRole()) || member.getUser().getEmail().equalsIgnoreCase(email)) {
            throw new AccessDeniedException("Le compte propriétaire ne peut pas être désactivé ici");
        }
        member.setActive(false);
        memberships.save(member);
    }

    private RoomMembership findMember(Long roomId, Long membershipId) {
        return memberships.findByIdAndRoom_Id(membershipId, roomId)
                .orElseThrow(() -> new AccessDeniedException("Membre introuvable dans cette salle"));
    }

    private static TeamMember toResponse(RoomMembership member) {
        return new TeamMember(member.getId(), member.getUser().getId(), member.getUser().getNom(),
                member.getUser().getEmail(), member.getRole(), member.isActive(),
                Set.copyOf(member.getPermissions()));
    }

    public record TeamMember(Long id, Long userId, String name, String email, String role,
                             boolean active, Set<RoomPermission> permissions) {}

    public record TeamUpdate(String role, Boolean active, Set<RoomPermission> permissions) {}
}
