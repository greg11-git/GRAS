package com.gras.grasbackend.repository;

import com.gras.grasbackend.entity.Tarif;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface TarifRepository extends JpaRepository<Tarif, Long> {
    List<Tarif> findAllByRoom_Id(Long roomId);
    Optional<Tarif> findByIdAndRoom_Id(Long id, Long roomId);
}
