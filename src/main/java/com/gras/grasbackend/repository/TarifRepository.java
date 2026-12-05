package com.gras.grasbackend.repository;

import com.gras.grasbackend.entity.Tarif;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface TarifRepository extends JpaRepository<Tarif, Long> {
    Optional<Tarif> findByIdAndRoom_Id(Long id, Long roomId);
}
