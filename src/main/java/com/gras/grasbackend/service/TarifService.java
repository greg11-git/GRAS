package com.gras.grasbackend.service;

import com.gras.grasbackend.entity.Tarif;
import com.gras.grasbackend.exception.ResourceNotFoundException;
import com.gras.grasbackend.repository.TarifRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class TarifService {

    private final TarifRepository repository;

    public TarifService(TarifRepository repository) {
        this.repository = repository;
    }

    public List<Tarif> getAllTarifs() {
        return repository.findAll();
    }

    public Optional<Tarif> getTarifById(Long id) {
        return repository.findById(id);
    }

    @Transactional
    public Tarif createTarif(Tarif tarif) {
        validate(tarif);
        tarif.setId(null);
        tarif.setCreatedAt(LocalDateTime.now());
        tarif.setUpdatedAt(LocalDateTime.now());
        if (tarif.getActif() == null) {
            tarif.setActif(1F);
        }
        return repository.save(tarif);
    }

    @Transactional
    public Tarif updateTarif(Long id, Tarif changes) {
        validate(changes);
        Tarif tarif = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tarif introuvable"));
        tarif.setNom(changes.getNom());
        tarif.setDureeMinutes(changes.getDureeMinutes());
        tarif.setPrix(changes.getPrix());
        tarif.setActif(changes.getActif());
        tarif.setUpdatedAt(LocalDateTime.now());
        return repository.save(tarif);
    }

    public void deleteTarif(Long id) {
        repository.deleteById(id);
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
