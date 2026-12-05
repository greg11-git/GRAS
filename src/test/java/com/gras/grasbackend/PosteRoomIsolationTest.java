package com.gras.grasbackend;

import com.gras.grasbackend.entity.Poste;
import com.gras.grasbackend.entity.Room;
import com.gras.grasbackend.repository.PosteRepository;
import com.gras.grasbackend.repository.TarifRepository;
import com.gras.grasbackend.security.RoomAccessService;
import com.gras.grasbackend.security.RoomPermission;
import com.gras.grasbackend.service.PosteService;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PosteRoomIsolationTest {
    private final PosteRepository postes = mock(PosteRepository.class);
    private final TarifRepository tarifs = mock(TarifRepository.class);
    private final RoomAccessService rooms = mock(RoomAccessService.class);
    private final PosteService service = new PosteService(postes, tarifs, rooms);

    @Test
    void readingAnIdUsesRoomScopedRepository() {
        Room room = new Room();
        room.setId(3L);
        when(rooms.requirePermission("owner@example.test", 3L, RoomPermission.READ_POSTES))
                .thenReturn(room);
        when(postes.findByIdAndRoom_Id(9L, 3L)).thenReturn(Optional.empty());

        assertTrue(service.getPosteById(9L, 3L, "owner@example.test").isEmpty());
        verify(postes).findByIdAndRoom_Id(9L, 3L);
    }

    @Test
    void creatingPosteUsesAuthenticatedRoomNotRequestBody() {
        Room room = new Room();
        room.setId(3L);
        Room foreign = new Room();
        foreign.setId(4L);
        Poste input = new Poste();
        input.setCode("P-1");
        input.setRoom(foreign);
        when(rooms.requirePermission("owner@example.test", 3L, RoomPermission.MANAGE_POSTES))
                .thenReturn(room);
        when(postes.save(input)).thenAnswer(call -> call.getArgument(0));

        Poste created = service.createPoste(input, 3L, "owner@example.test");

        assertEquals(3L, created.getRoom().getId());
    }
}
