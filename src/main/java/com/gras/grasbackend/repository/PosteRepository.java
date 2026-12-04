package com.gras.grasbackend.repository;

import com.gras.grasbackend.entity.Poste;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PosteRepository extends JpaRepository<Poste, Long> {
    boolean existsByIdAndTarifs_Id(Long posteId, Long tarifId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Poste p where p.id = :id")
    Optional<Poste> findByIdForUpdate(@Param("id") Long id);
}
