package com.gras.grasbackend;

import com.gras.grasbackend.entity.Room;
import com.gras.grasbackend.entity.Session;
import com.gras.grasbackend.entity.SessionEvent;
import com.gras.grasbackend.repository.SessionEventRepository;
import com.gras.grasbackend.service.SessionEventService;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SessionEventRoomIsolationTest {
    private final SessionEventRepository events = mock(SessionEventRepository.class);
    private final ObjectMapper mapper = mock(ObjectMapper.class);
    private final SessionEventService service = new SessionEventService(events, mapper);

    @Test
    void eventInheritsRoomFromItsSession() throws Exception {
        Room room = new Room();
        room.setId(7L);
        Session session = new Session();
        session.setId(21L);
        session.setRoom(room);
        when(mapper.writeValueAsString(any())).thenReturn("{}");
        when(events.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        SessionEvent saved = service.record(session, "START", Map.of());

        assertEquals(7L, saved.getRoomId());
        assertEquals(21L, saved.getSessionId());
    }

    @Test
    void readsOnlyEventsWithinSelectedRoom() {
        when(events.findByRoomIdAndSessionIdOrderByEventTimeAsc(7L, 21L)).thenReturn(List.of());

        service.getBySessionId(21L, 7L);

        verify(events).findByRoomIdAndSessionIdOrderByEventTimeAsc(7L, 21L);
    }
}
