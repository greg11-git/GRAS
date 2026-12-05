package com.gras.grasbackend.repository;

import com.gras.grasbackend.entity.RoomMembership;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoomMembershipRepository extends JpaRepository<RoomMembership, Long> {
    Optional<RoomMembership> findByUser_EmailIgnoreCaseAndRoom_Id(String email, Long roomId);
}
