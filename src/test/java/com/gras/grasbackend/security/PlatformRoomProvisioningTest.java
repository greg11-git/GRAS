package com.gras.grasbackend.security;

import com.gras.grasbackend.entity.Room;
import com.gras.grasbackend.repository.RoomRepository;
import com.gras.grasbackend.service.AuditLogService;
import com.gras.grasbackend.service.PlatformRoomService;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PlatformRoomProvisioningTest {
    private final PlatformAccessService access = mock(PlatformAccessService.class);
    private final RoomRepository rooms = mock(RoomRepository.class);
    private final AuditLogService audit = mock(AuditLogService.class);
    private final PlatformRoomService service = new PlatformRoomService(access, rooms, audit);

    @Test
    void roomOwnerCannotCreateAnotherCustomerRoom() {
        doThrow(new AccessDeniedException("denied")).when(access).requirePlatformAdmin("owner@example.test");
        assertThrows(AccessDeniedException.class,
                () -> service.create("owner@example.test", "Nouvelle salle"));
        verifyNoInteractions(rooms, audit);
    }

    @Test
    void newRoomAwaitsAnOwnerAndIsAudited() {
        when(rooms.save(any(Room.class))).thenAnswer(call -> {
            Room room = call.getArgument(0);
            room.setId(12L);
            return room;
        });

        var created = service.create("platform@example.test", "  Nouvelle salle  ");

        assertEquals("Nouvelle salle", created.name());
        assertEquals("PENDING", created.status());
        verify(rooms).save(argThat(room -> "PENDING".equals(room.getStatus())
                && "Nouvelle salle".equals(room.getName())));
        verify(audit).record("platform@example.test", 12L, "ROOM_CREATED", "ROOM", 12L,
                null, "PENDING");
    }
}
