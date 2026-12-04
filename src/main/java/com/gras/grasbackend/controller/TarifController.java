package com.gras.grasbackend.controller;

import com.gras.grasbackend.entity.Tarif;
import com.gras.grasbackend.service.TarifService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tarifs")
public class TarifController {

    private final TarifService service;

    public TarifController(TarifService service) {
        this.service = service;
    }

    @GetMapping
    public List<Tarif> getAllTarifs() {
        return service.getAllTarifs();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Tarif> getTarif(@PathVariable Long id) {
        return service.getTarifById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Tarif> createTarif(@RequestBody Tarif tarif) {
        return ResponseEntity.ok(service.createTarif(tarif));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Tarif> updateTarif(@PathVariable Long id, @RequestBody Tarif tarif) {
        return ResponseEntity.ok(service.updateTarif(id, tarif));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteTarif(@PathVariable Long id) {
        service.deleteTarif(id);
        return ResponseEntity.noContent().build();
    }
}
