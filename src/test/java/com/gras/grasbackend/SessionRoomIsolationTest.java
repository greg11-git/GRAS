package com.gras.grasbackend;

import com.gras.grasbackend.entity.Poste;
import com.gras.grasbackend.entity.Room;
import com.gras.grasbackend.entity.Session;
import com.gras.grasbackend.entity.Tarif;
import com.gras.grasbackend.repository.PosteRepository;
import com.gras.grasbackend.repository.SessionRepository;
import com.gras.grasbackend.repository.TarifRepository;
import com.gras.grasbackend.repository.UserRepository;
import com.gras.grasbackend.security.RoomAccessService;
import com.gras.grasbackend.security.RoomPermission;
import com.gras.grasbackend.service.DeviceCommandService;
import com.gras.grasbackend.service.SessionEventService;
import com.gras.grasbackend.service.SessionService;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SessionRoomIsolationTest {
    private final SessionRepository sessions = mock(SessionRepository.class);
    private final SessionEventService events = mock(SessionEventService.class);
    private final DeviceCommandService commands = mock(DeviceCommandService.class);
    private final PosteRepository postes = mock(PosteRepository.class);
    private final TarifRepository tarifs = mock(TarifRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final RoomAccessService access = mock(RoomAccessService.class);
    private final SessionService service = new SessionService(
            sessions, events, commands, postes, tarifs, users, access);

    @Test
    void creatingSessionCannotReferencePosteFromAnotherRoom() {
        Room room = new Room();
        room.setId(2L);
        when(access.requirePermission("operator@example.test", 2L, RoomPermission.MANAGE_SESSIONS))
                .thenReturn(room);
        when(postes.findByIdAndRoom_Id(17L, 2L)).thenReturn(Optional.empty());
        Session request = new Session();
        Poste poste = new Poste();
        poste.setId(17L);
        Tarif tarif = new Tarif();
        tarif.setId(4L);
        request.setPoste(poste);
        request.setTarif(tarif);

        assertThrows(RuntimeException.class,
                () -> service.createSession(request, 2L, "operator@example.test"));

        verify(postes).findByIdAndRoom_Id(17L, 2L);
        verify(sessions, never()).save(any());
    }
}
