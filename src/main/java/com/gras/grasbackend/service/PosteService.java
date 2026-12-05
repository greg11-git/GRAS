package com.gras.grasbackend.service;

import com.gras.grasbackend.entity.Poste;
import com.gras.grasbackend.entity.Tarif;
import com.gras.grasbackend.exception.ResourceNotFoundException;
import com.gras.grasbackend.repository.PosteRepository;
import com.gras.grasbackend.repository.TarifRepository;
import com.gras.grasbackend.security.RoomAccessService;
import com.gras.grasbackend.security.RoomPermission;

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
    private final RoomAccessService roomAccess;

    public PosteService(PosteRepository posteRepository, TarifRepository tarifRepository, RoomAccessService roomAccess){
        this.posteRepository=posteRepository;
        this.tarifRepository = tarifRepository;
        this.roomAccess = roomAccess;
    }

    public List<Poste> getAllPostes(Long roomId, String actorEmail){
        roomAccess.requirePermission(actorEmail, roomId, RoomPermission.READ_POSTES);
        return posteRepository.findAllByRoom_Id(roomId);
    }

    public Optional<Poste> getPosteById(Long id, Long roomId, String actorEmail){
        roomAccess.requirePermission(actorEmail, roomId, RoomPermission.READ_POSTES);
        return posteRepository.findByIdAndRoom_Id(id, roomId);
    }

    public Poste createPoste(Poste poste, Long roomId, String actorEmail){
        validateCode(poste.getCode());
        poste.setId(null);
        poste.setRoom(roomAccess.requirePermission(actorEmail, roomId, RoomPermission.MANAGE_POSTES));
        poste.setTarifs(resolveTarifs(poste.getTarifs(), roomId));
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

    public Poste updatePoste(Long id, Poste changes, Long roomId, String actorEmail) {
        roomAccess.requirePermission(actorEmail, roomId, RoomPermission.MANAGE_POSTES);
        validateCode(changes.getCode());
        Poste poste = posteRepository.findByIdAndRoom_Id(id, roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Poste introuvable"));
        poste.setCode(changes.getCode());
        poste.setNom(changes.getNom());
        poste.setType(changes.getType());
        poste.setStatut(changes.getStatut());
        poste.setActif(changes.getActif());
        poste.setTarifs(resolveTarifs(changes.getTarifs(), roomId));
        poste.setUpdatedAt(LocalDateTime.now());
        return posteRepository.save(poste);
    }

    public void deletePoste(Long id, Long roomId, String actorEmail) {
        roomAccess.requirePermission(actorEmail, roomId, RoomPermission.MANAGE_POSTES);
        Poste poste = posteRepository.findByIdAndRoom_Id(id, roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Poste introuvable"));
        posteRepository.delete(poste);
    }

    private Set<Tarif> resolveTarifs(Set<Tarif> requestedTarifs, Long roomId) {
        Set<Tarif> resolved = new LinkedHashSet<>();
        if (requestedTarifs == null) {
            return resolved;
        }
        for (Tarif requestedTarif : requestedTarifs) {
            if (requestedTarif.getId() == null) {
                throw new IllegalArgumentException("Chaque tarif associé doit avoir un identifiant");
            }
            resolved.add(tarifRepository.findByIdAndRoom_Id(requestedTarif.getId(), roomId)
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
