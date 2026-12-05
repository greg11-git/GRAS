package com.gras.grasbackend.service;

import com.gras.grasbackend.entity.AuditEvent;
import com.gras.grasbackend.repository.AuditEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogService {
    private final AuditEventRepository events;

    public AuditLogService(AuditEventRepository events) {
        this.events = events;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(String actorEmail, Long roomId, String action, String targetType,
                       Long targetId, String before, String after) {
        AuditEvent event = new AuditEvent();
        event.setActorEmail(actorEmail);
        event.setRoomId(roomId);
        event.setAction(action);
        event.setTargetType(targetType);
        event.setTargetId(targetId);
        event.setBeforeValue(before);
        event.setAfterValue(after);
        events.save(event);
    }
}
