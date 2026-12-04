package com.gras.grasbackend.controller;

import com.gras.grasbackend.entity.Poste;
import com.gras.grasbackend.service.PosteService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/postes")
public class PosteController {

    private final PosteService posteService;

    public PosteController(PosteService posteService){
        this.posteService = posteService;
    }

    @GetMapping
    public ResponseEntity<List<Poste>>getAllPostes(){
        return ResponseEntity.ok(posteService.getAllPostes());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Poste>getPosteById(@PathVariable Long id){

        return posteService.getPosteById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Poste>createPoste(@RequestBody Poste poste){
        return ResponseEntity.ok(posteService.createPoste(poste));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Poste> updatePoste(@PathVariable Long id, @RequestBody Poste poste) {
        return ResponseEntity.ok(posteService.updatePoste(id, poste));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void>deletePoste(@PathVariable Long id){
        posteService.deletePoste(id);

        return ResponseEntity.noContent().build();
    }
}
