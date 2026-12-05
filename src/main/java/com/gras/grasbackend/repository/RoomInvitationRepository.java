package com.gras.grasbackend.repository;

import com.gras.grasbackend.entity.RoomInvitation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface RoomInvitationRepository extends JpaRepository<RoomInvitation, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from RoomInvitation i join fetch i.room where i.tokenHash = :hash")
    Optional<RoomInvitation> findByTokenHashForUpdate(@Param("hash") String hash);
}
