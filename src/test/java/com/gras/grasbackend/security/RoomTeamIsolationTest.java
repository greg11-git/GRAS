package com.gras.grasbackend.security;

import com.gras.grasbackend.entity.Room;
import com.gras.grasbackend.entity.RoomMembership;
import com.gras.grasbackend.entity.User;
import com.gras.grasbackend.repository.RoomMembershipRepository;
import com.gras.grasbackend.service.RoomTeamService;
import com.gras.grasbackend.service.AuditLogService;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class RoomTeamIsolationTest {
    private final RoomMembershipRepository memberships = mock(RoomMembershipRepository.class);
    private final RoomAccessService access = mock(RoomAccessService.class);
    private final AuditLogService audit = mock(AuditLogService.class);
    private final RoomTeamService team = new RoomTeamService(memberships, access, audit);

    @Test
    void listsOnlyMembersOfAuthorizedRoom() {
        Room room = new Room();
        room.setId(7L);
        User member = new User();
        member.setId(3L);
        member.setNom("Camille");
        member.setEmail("camille@example.test");
        RoomMembership membership = new RoomMembership();
        membership.setId(12L);
        membership.setRoom(room);
        membership.setUser(member);
        membership.setRole("EMPLOYEE");
        membership.setPermissions(Set.of(RoomPermission.READ_SESSIONS));
        when(memberships.findAllByRoom_Id(7L)).thenReturn(List.of(membership));

        var result = team.list("owner@example.test", 7L);

        verify(access).requireOwner("owner@example.test", 7L);
        verify(memberships).findAllByRoom_Id(7L);
        verify(memberships, never()).findAll();
        assertEquals(1, result.size());
        assertEquals("camille@example.test", result.get(0).email());
    }

    @Test
    void cannotChangeMemberThroughAnotherRoomsId() {
        when(memberships.findByIdAndRoom_Id(12L, 7L)).thenReturn(Optional.empty());

        assertThrows(AccessDeniedException.class, () -> team.update(
                "owner@example.test", 7L, 12L,
                new RoomTeamService.TeamUpdate("EMPLOYEE", true, Set.of(RoomPermission.READ_SESSIONS))));
        verify(memberships, never()).save(any());
    }

    @Test
    void nonOwnerCannotReceiveAccountOrFinancialPermissions() {
        Room room = new Room();
        room.setId(7L);
        RoomMembership membership = new RoomMembership();
        membership.setId(12L);
        membership.setRoom(room);
        membership.setRole("EMPLOYEE");
        User member = new User();
        member.setEmail("staff@example.test");
        membership.setUser(member);
        when(memberships.findByIdAndRoom_Id(12L, 7L)).thenReturn(Optional.of(membership));

        assertThrows(IllegalArgumentException.class, () -> team.update(
                "owner@example.test", 7L, 12L,
                new RoomTeamService.TeamUpdate("MANAGER", true, Set.of(RoomPermission.READ_FINANCES))));
        verify(memberships, never()).save(any());
    }

    @Test
    void permissionChangeLeavesAnAuditRecord() {
        Room room = new Room();
        room.setId(7L);
        User member = new User();
        member.setEmail("staff@example.test");
        member.setId(3L);
        RoomMembership membership = new RoomMembership();
        membership.setId(12L);
        membership.setRoom(room);
        membership.setUser(member);
        membership.setRole("EMPLOYEE");
        when(memberships.findByIdAndRoom_Id(12L, 7L)).thenReturn(Optional.of(membership));
        when(memberships.save(membership)).thenReturn(membership);

        team.update("owner@example.test", 7L, 12L,
                new RoomTeamService.TeamUpdate("MANAGER", true, Set.of(RoomPermission.READ_SESSIONS)));

        verify(audit).record(eq("owner@example.test"), eq(7L), eq("TEAM_ACCESS_UPDATED"),
                eq("ROOM_MEMBERSHIP"), eq(12L), anyString(), anyString());
    }
}
