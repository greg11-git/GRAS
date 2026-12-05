package com.gras.grasbackend;

import com.gras.grasbackend.entity.Room;
import com.gras.grasbackend.entity.Tarif;
import com.gras.grasbackend.repository.TarifRepository;
import com.gras.grasbackend.security.RoomAccessService;
import com.gras.grasbackend.security.RoomPermission;
import com.gras.grasbackend.service.TarifService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TarifRoomIsolationTest {
    private final TarifRepository tarifs = mock(TarifRepository.class);
    private final RoomAccessService access = mock(RoomAccessService.class);
    private final TarifService service = new TarifService(tarifs, access);

    @Test
    void idLookupCannotReadAnotherRoom() {
        Room room = new Room();
        room.setId(5L);
        when(access.requirePermission("owner@example.test", 5L, RoomPermission.READ_TARIFS))
                .thenReturn(room);
        when(tarifs.findByIdAndRoom_Id(11L, 5L)).thenReturn(Optional.empty());

        assertTrue(service.getTarifById(11L, 5L, "owner@example.test").isEmpty());
        verify(tarifs).findByIdAndRoom_Id(11L, 5L);
    }

    @Test
    void roomFromRequestBodyIsIgnored() {
        Room room = new Room();
        room.setId(5L);
        Room foreign = new Room();
        foreign.setId(6L);
        Tarif input = new Tarif();
        input.setRoom(foreign);
        input.setNom("60 minutes");
        input.setDureeMinutes(60);
        input.setPrix(new BigDecimal("1000"));
        when(access.requirePermission("owner@example.test", 5L, RoomPermission.MANAGE_TARIFS))
                .thenReturn(room);
        when(tarifs.save(input)).thenAnswer(call -> call.getArgument(0));

        assertEquals(5L, service.createTarif(input, 5L, "owner@example.test").getRoom().getId());
    }
}
