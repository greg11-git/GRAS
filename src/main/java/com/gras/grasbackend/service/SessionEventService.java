package com.gras.grasbackend.service;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.gras.grasbackend.entity.SessionEvent;
import com.gras.grasbackend.entity.Session;
import com.gras.grasbackend.repository.SessionEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class SessionEventService {

    private final SessionEventRepository repository;
    private final ObjectMapper objectMapper;

    public SessionEventService(SessionEventRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    public SessionEvent record(Session session, String eventType, Map<String, ?> details) {
        if (session == null || session.getId() == null || session.getRoom() == null
                || session.getRoom().getId() == null) {
            throw new IllegalArgumentException("Une session rattachée à une salle est obligatoire");
        }
        SessionEvent event = new SessionEvent();
        event.setSessionId(session.getId());
        event.setRoomId(session.getRoom().getId());
        event.setEventType(eventType);
        event.setEventTime(LocalDateTime.now());
        Map<String, Object> eventDetails = new LinkedHashMap<>();
        if (details != null) {
            eventDetails.putAll(details);
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && !"anonymousUser".equals(authentication.getPrincipal())) {
            eventDetails.putIfAbsent("actor", authentication.getName());
        }
        try {
            event.setDetails(objectMapper.writeValueAsString(eventDetails));
        } catch (JacksonException exception) {
            throw new IllegalArgumentException("Impossible d'encoder les détails de l'événement", exception);
        }
        return repository.save(event);
    }

    public List<SessionEvent> getBySessionId(Long sessionId, Long roomId) {
        return repository.findByRoomIdAndSessionIdOrderByEventTimeAsc(roomId, sessionId);
    }
}
