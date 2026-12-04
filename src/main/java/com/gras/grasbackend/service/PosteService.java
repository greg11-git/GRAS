package com.gras.grasbackend.service;

import com.gras.grasbackend.entity.Poste;
import com.gras.grasbackend.entity.Tarif;
import com.gras.grasbackend.exception.ResourceNotFoundException;
import com.gras.grasbackend.repository.PosteRepository;
import com.gras.grasbackend.repository.TarifRepository;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;

@Service
public class PosteService {
    private final PosteRepository posteRepository ;
    private final TarifRepository tarifRepository;

    public PosteService(PosteRepository posteRepository, TarifRepository tarifRepository){
        this.posteRepository=posteRepository;
        this.tarifRepository = tarifRepository;
    }

    public List<Poste> getAllPostes(){
        return posteRepository.findAll();
    }

    public Optional<Poste> getPosteById(Long id){
        return posteRepository.findById(id);
    }

    public Poste createPoste(Poste poste){
        validateCode(poste.getCode());
        poste.setId(null);
        poste.setTarifs(resolveTarifs(poste.getTarifs()));
        if (poste.getActif() == null) {
            poste.setActif(1F);
        }
        if (poste.getStatut() == null || poste.getStatut().isBlank()) {
            poste.setStatut("DISPONIBLE");
        }
        poste.setCreatedAt(LocalDateTime.now());
        poste.setUpdatedAt(LocalDateTime.now());
        return posteRepository.save(poste);
    }

    public Poste updatePoste(Long id, Poste changes) {
        validateCode(changes.getCode());
        Poste poste = posteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Poste introuvable"));
        poste.setCode(changes.getCode());
        poste.setNom(changes.getNom());
        poste.setType(changes.getType());
        poste.setStatut(changes.getStatut());
        poste.setActif(changes.getActif());
        poste.setTarifs(resolveTarifs(changes.getTarifs()));
        poste.setUpdatedAt(LocalDateTime.now());
        return posteRepository.save(poste);
    }

    public void deletePoste(Long id) {
        posteRepository.deleteById(id);
    }

    private Set<Tarif> resolveTarifs(Set<Tarif> requestedTarifs) {
        Set<Tarif> resolved = new LinkedHashSet<>();
        if (requestedTarifs == null) {
            return resolved;
        }
        for (Tarif requestedTarif : requestedTarifs) {
            if (requestedTarif.getId() == null) {
                throw new IllegalArgumentException("Chaque tarif associé doit avoir un identifiant");
            }
            resolved.add(tarifRepository.findById(requestedTarif.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Tarif introuvable")));
        }
        return resolved;
    }

    private void validateCode(String code) {
        if (code == null || code.isBlank() || code.length() > 50) {
            throw new IllegalArgumentException("Le code du poste est obligatoire et ne peut dépasser 50 caractères");
        }
    }
}
