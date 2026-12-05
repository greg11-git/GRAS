package com.gras.grasbackend;

import com.gras.grasbackend.entity.Device;
import com.gras.grasbackend.entity.Poste;
import com.gras.grasbackend.entity.Room;
import com.gras.grasbackend.repository.DeviceRepository;
import com.gras.grasbackend.repository.PosteRepository;
import com.gras.grasbackend.security.RoomAccessService;
import com.gras.grasbackend.security.RoomPermission;
import com.gras.grasbackend.service.DeviceService;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DeviceRoomIsolationTest {
    private final DeviceRepository devices = mock(DeviceRepository.class);
    private final PosteRepository postes = mock(PosteRepository.class);
    private final RoomAccessService access = mock(RoomAccessService.class);
    private final DeviceService service = new DeviceService(devices, postes, access);

    @Test
    void cannotAttachDeviceToPosteFromAnotherRoom() {
        Room room = new Room();
        room.setId(3L);
        when(access.requirePermission("owner@example.test", 3L, RoomPermission.MANAGE_DEVICES))
                .thenReturn(room);
        when(postes.findByIdAndRoom_Id(9L, 3L)).thenReturn(Optional.empty());
        Device input = new Device();
        input.setDeviceCode("D-1");
        Poste foreignPoste = new Poste();
        foreignPoste.setId(9L);
        input.setPoste(foreignPoste);

        assertThrows(RuntimeException.class,
                () -> service.createDevice(input, 3L, "owner@example.test"));

        verify(postes).findByIdAndRoom_Id(9L, 3L);
        verify(devices, never()).save(any());
    }
}
