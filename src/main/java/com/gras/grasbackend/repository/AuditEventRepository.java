package com.gras.grasbackend.repository;

import com.gras.grasbackend.entity.AuditEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {
    List<AuditEvent> findTop100ByRoomIdOrderByOccurredAtDesc(Long roomId);
    List<AuditEvent> findTop100ByOrderByOccurredAtDesc();
}
