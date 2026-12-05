package com.gras.grasbackend.security;

import com.gras.grasbackend.entity.Room;
import com.gras.grasbackend.entity.RoomMembership;
import com.gras.grasbackend.repository.RoomMembershipRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;
import java.util.Set;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RoomAccessServiceTest {

    private final RoomMembershipRepository memberships = mock(RoomMembershipRepository.class);
    private final RoomAccessService access = new RoomAccessService(memberships);

    @Test
    void memberCanUseOwnActiveRoom() {
        Room room = new Room();
        room.setId(7L);
        room.setStatus("ACTIVE");
        RoomMembership membership = new RoomMembership();
        membership.setRoom(room);
        membership.setRole("OWNER");
        when(memberships.findByUser_EmailIgnoreCaseAndRoom_Id("owner@example.test", 7L))
                .thenReturn(Optional.of(membership));

        assertEquals(7L, access.requireRoom("owner@example.test", 7L).getId());
    }

    @Test
    void anotherRoomsIdDoesNotGrantAccess() {
        when(memberships.findByUser_EmailIgnoreCaseAndRoom_Id("owner@example.test", 8L))
                .thenReturn(Optional.empty());
        assertThrows(AccessDeniedException.class, () -> access.requireRoom("owner@example.test", 8L));
    }

    @Test
    void suspendedRoomDeniesExistingMember() {
        Room room = new Room();
        room.setId(7L);
        room.setStatus("SUSPENDED");
        RoomMembership membership = new RoomMembership();
        membership.setRoom(room);
        membership.setRole("OWNER");
        when(memberships.findByUser_EmailIgnoreCaseAndRoom_Id("owner@example.test", 7L))
                .thenReturn(Optional.of(membership));

        assertThrows(AccessDeniedException.class, () -> access.requireRoom("owner@example.test", 7L));
    }

    @Test
    void ownerCanManagePostes() {
        Room room = new Room();
        room.setId(7L);
        room.setStatus("ACTIVE");
        RoomMembership membership = new RoomMembership();
        membership.setRoom(room);
        membership.setRole("OWNER");
        when(memberships.findByUser_EmailIgnoreCaseAndRoom_Id("owner@example.test", 7L))
                .thenReturn(Optional.of(membership));

        assertEquals(7L, access.requirePermission("owner@example.test", 7L,
                RoomPermission.MANAGE_POSTES).getId());
    }

    @Test
    void employeeNeedsExplicitPermission() {
        Room room = new Room();
        room.setId(7L);
        room.setStatus("ACTIVE");
        RoomMembership membership = new RoomMembership();
        membership.setRoom(room);
        membership.setRole("EMPLOYEE");
        when(memberships.findByUser_EmailIgnoreCaseAndRoom_Id("staff@example.test", 7L))
                .thenReturn(Optional.of(membership));

        assertThrows(AccessDeniedException.class, () -> access.requirePermission(
                "staff@example.test", 7L, RoomPermission.MANAGE_POSTES));
        membership.setPermissions(Set.of(RoomPermission.READ_POSTES));
        assertEquals(7L, access.requirePermission("staff@example.test", 7L,
                RoomPermission.READ_POSTES).getId());
    }

    @Test
    void employeeCannotManageTeamEvenIfPermissionWasStored() {
        Room room = new Room();
        room.setId(7L);
        room.setStatus("ACTIVE");
        RoomMembership membership = new RoomMembership();
        membership.setRoom(room);
        membership.setRole("EMPLOYEE");
        membership.setPermissions(Set.of(RoomPermission.MANAGE_USERS));
        when(memberships.findByUser_EmailIgnoreCaseAndRoom_Id("staff@example.test", 7L))
                .thenReturn(Optional.of(membership));

        assertThrows(AccessDeniedException.class,
                () -> access.requireOwner("staff@example.test", 7L));
    }

    @Test
    void roomListComesOnlyFromAuthenticatedMemberships() {
        Room room = new Room();
        room.setId(12L);
        room.setName("Salle de Douala");
        room.setStatus("ACTIVE");
        RoomMembership membership = new RoomMembership();
        membership.setRoom(room);
        membership.setRole("OWNER");
        when(memberships.findAllByUser_EmailIgnoreCase("owner@example.test"))
                .thenReturn(List.of(membership));

        var result = access.listRooms("owner@example.test");

        assertEquals(1, result.size());
        assertEquals(12L, result.get(0).id());
        assertEquals("OWNER", result.get(0).role());
    }
}
