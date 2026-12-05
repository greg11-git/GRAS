package com.gras.grasbackend.controller;

import com.gras.grasbackend.entity.Tarif;
import com.gras.grasbackend.service.TarifService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.List;

@RestController
@RequestMapping("/api/tarifs")
public class TarifController {

    private final TarifService service;

    public TarifController(TarifService service) {
        this.service = service;
    }

    @GetMapping
    public List<Tarif> getAllTarifs(@RequestHeader("X-GRAS-Room-ID") Long roomId,
            @AuthenticationPrincipal String email) {
        return service.getAllTarifs(roomId, email);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Tarif> getTarif(@PathVariable Long id,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, @AuthenticationPrincipal String email) {
        return service.getTarifById(id, roomId, email)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Tarif> createTarif(@RequestBody Tarif tarif,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, @AuthenticationPrincipal String email) {
        return ResponseEntity.ok(service.createTarif(tarif, roomId, email));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Tarif> updateTarif(@PathVariable Long id, @RequestBody Tarif tarif,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, @AuthenticationPrincipal String email) {
        return ResponseEntity.ok(service.updateTarif(id, tarif, roomId, email));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTarif(@PathVariable Long id,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, @AuthenticationPrincipal String email) {
        service.deleteTarif(id, roomId, email);
        return ResponseEntity.noContent().build();
    }
}
