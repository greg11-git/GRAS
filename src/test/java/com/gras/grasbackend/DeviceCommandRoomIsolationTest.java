package com.gras.grasbackend;

import com.gras.grasbackend.entity.Device;
import com.gras.grasbackend.entity.DeviceCommand;
import com.gras.grasbackend.entity.Room;
import com.gras.grasbackend.repository.DeviceCommandRepository;
import com.gras.grasbackend.repository.DeviceRepository;
import com.gras.grasbackend.repository.PosteRepository;
import com.gras.grasbackend.repository.SessionRepository;
import com.gras.grasbackend.security.RoomAccessService;
import com.gras.grasbackend.security.RoomPermission;
import com.gras.grasbackend.service.DeviceCommandService;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DeviceCommandRoomIsolationTest {
    private final DeviceCommandRepository commands = mock(DeviceCommandRepository.class);
    private final DeviceRepository devices = mock(DeviceRepository.class);
    private final PosteRepository postes = mock(PosteRepository.class);
    private final SessionRepository sessions = mock(SessionRepository.class);
    private final RoomAccessService access = mock(RoomAccessService.class);
    private final DeviceCommandService service = new DeviceCommandService(
            commands, devices, postes, sessions, mock(ObjectMapper.class), access);

    @Test
    void commandCannotTargetAnotherRoomsDevice() {
        Room room = new Room();
        room.setId(3L);
        when(access.requirePermission("owner@example.test", 3L, RoomPermission.MANAGE_DEVICES))
                .thenReturn(room);
        when(devices.findByIdAndRoom_Id(8L, 3L)).thenReturn(Optional.empty());
        DeviceCommand input = new DeviceCommand();
        input.setCommandType("STOP");
        Device foreign = new Device();
        foreign.setId(8L);
        input.setDevice(foreign);

        assertThrows(RuntimeException.class,
                () -> service.createCommand(input, 3L, "owner@example.test"));

        verify(devices).findByIdAndRoom_Id(8L, 3L);
        verify(commands, never()).save(any());
    }
}
