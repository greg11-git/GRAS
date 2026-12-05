package com.gras.grasbackend.repository;

import com.gras.grasbackend.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomRepository extends JpaRepository<Room, Long> {
    long countByStatus(String status);
}
