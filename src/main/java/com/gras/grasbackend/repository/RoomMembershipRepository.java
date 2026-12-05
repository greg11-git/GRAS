package com.gras.grasbackend.repository;

import com.gras.grasbackend.entity.RoomMembership;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.Optional;
import java.util.List;

public interface RoomMembershipRepository extends JpaRepository<RoomMembership, Long> {
    boolean existsByRoom_IdAndRole(Long roomId, String role);
    Optional<RoomMembership> findByUser_EmailIgnoreCaseAndRoom_Id(String email, Long roomId);
    List<RoomMembership> findAllByUser_EmailIgnoreCase(String email);
    List<RoomMembership> findAllByRoom_Id(Long roomId);
    Optional<RoomMembership> findByIdAndRoom_Id(Long id, Long roomId);
    @EntityGraph(attributePaths = {"room", "user"})
    List<RoomMembership> findAllByRoom_IdInAndRole(List<Long> roomIds, String role);
}
