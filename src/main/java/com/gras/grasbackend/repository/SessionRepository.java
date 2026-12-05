package com.gras.grasbackend.repository;

import com.gras.grasbackend.entity.Session;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SessionRepository extends JpaRepository<Session, Long> {
    List<Session> findAllByRoom_Id(Long roomId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Session s where s.id = :id")
    Optional<Session> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Session s where s.id = :id and s.room.id = :roomId")
    Optional<Session> findByIdAndRoom_IdForUpdate(@Param("id") Long id, @Param("roomId") Long roomId);

    Optional<Session> findByIdAndRoom_Id(Long id, Long roomId);

    @Query("select s.id from Session s where s.statut = :status")
    List<Long> findIdsByStatut(@Param("status") String status);

    boolean existsByPoste_IdAndStatutIn(Long posteId, Collection<String> statuses);

    long countByRoom_IdAndStatutIn(Long roomId, Collection<String> statuts);
    long countByRoom_Id(Long roomId);
}
