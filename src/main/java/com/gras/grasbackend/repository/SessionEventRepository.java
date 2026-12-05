package com.gras.grasbackend.repository;

import com.gras.grasbackend.entity.SessionEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SessionEventRepository extends JpaRepository<SessionEvent, Long> {

    List<SessionEvent> findByRoomIdAndSessionIdOrderByEventTimeAsc(Long roomId, Long sessionId);
}
