package com.gras.grasbackend.service;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.gras.grasbackend.entity.SessionEvent;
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

    public SessionEvent record(Long sessionId, String eventType, Map<String, ?> details) {
        SessionEvent event = new SessionEvent();
        event.setSessionId(sessionId);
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

    public List<SessionEvent> getBySessionId(Long sessionId) {
        return repository.findBySessionIdOrderByEventTimeAsc(sessionId);
    }
}
