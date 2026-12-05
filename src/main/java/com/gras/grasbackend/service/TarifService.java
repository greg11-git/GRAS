package com.gras.grasbackend.service;

import com.gras.grasbackend.entity.Tarif;
import com.gras.grasbackend.exception.ResourceNotFoundException;
import com.gras.grasbackend.repository.TarifRepository;
import com.gras.grasbackend.security.RoomAccessService;
import com.gras.grasbackend.security.RoomPermission;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class TarifService {

    private final TarifRepository repository;
    private final RoomAccessService roomAccess;

    public TarifService(TarifRepository repository, RoomAccessService roomAccess) {
        this.repository = repository;
        this.roomAccess = roomAccess;
    }

    public List<Tarif> getAllTarifs(Long roomId, String email) {
        roomAccess.requirePermission(email, roomId, RoomPermission.READ_TARIFS);
        return repository.findAllByRoom_Id(roomId);
    }

    public Optional<Tarif> getTarifById(Long id, Long roomId, String email) {
        roomAccess.requirePermission(email, roomId, RoomPermission.READ_TARIFS);
        return repository.findByIdAndRoom_Id(id, roomId);
    }

    @Transactional
    public Tarif createTarif(Tarif tarif, Long roomId, String email) {
        validate(tarif);
        tarif.setId(null);
        tarif.setRoom(roomAccess.requirePermission(email, roomId, RoomPermission.MANAGE_TARIFS));
        tarif.setCreatedAt(LocalDateTime.now());
        tarif.setUpdatedAt(LocalDateTime.now());
        if (tarif.getActif() == null) {
            tarif.setActif(1F);
        }
        return repository.save(tarif);
    }

    @Transactional
    public Tarif updateTarif(Long id, Tarif changes, Long roomId, String email) {
        roomAccess.requirePermission(email, roomId, RoomPermission.MANAGE_TARIFS);
        validate(changes);
        Tarif tarif = repository.findByIdAndRoom_Id(id, roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Tarif introuvable"));
        tarif.setNom(changes.getNom());
        tarif.setDureeMinutes(changes.getDureeMinutes());
        tarif.setPrix(changes.getPrix());
        tarif.setActif(changes.getActif());
        tarif.setUpdatedAt(LocalDateTime.now());
        return repository.save(tarif);
    }

    public void deleteTarif(Long id, Long roomId, String email) {
        roomAccess.requirePermission(email, roomId, RoomPermission.MANAGE_TARIFS);
        Tarif tarif = repository.findByIdAndRoom_Id(id, roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Tarif introuvable"));
        repository.delete(tarif);
    }

    private void validate(Tarif tarif) {
        if (tarif.getNom() == null || tarif.getNom().isBlank()) {
            throw new IllegalArgumentException("Le nom du tarif est obligatoire");
        }
        if (tarif.getDureeMinutes() == null || tarif.getDureeMinutes() <= 0) {
            throw new IllegalArgumentException("La durée doit être supérieure à 0");
        }
        if (tarif.getPrix() == null || tarif.getPrix().signum() < 0) {
            throw new IllegalArgumentException("Le prix doit être positif ou nul");
        }
    }
}
