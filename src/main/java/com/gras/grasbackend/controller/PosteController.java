package com.gras.grasbackend.controller;

import com.gras.grasbackend.entity.Poste;
import com.gras.grasbackend.service.PosteService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
    public ResponseEntity<List<Poste>>getAllPostes(@RequestHeader("X-GRAS-Room-ID") Long roomId,
            @AuthenticationPrincipal String email){
        return ResponseEntity.ok(posteService.getAllPostes(roomId, email));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Poste>getPosteById(@PathVariable Long id,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, @AuthenticationPrincipal String email){

        return posteService.getPosteById(id, roomId, email)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Poste>createPoste(@RequestBody Poste poste,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, @AuthenticationPrincipal String email){
        return ResponseEntity.ok(posteService.createPoste(poste, roomId, email));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Poste> updatePoste(@PathVariable Long id, @RequestBody Poste poste,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, @AuthenticationPrincipal String email) {
        return ResponseEntity.ok(posteService.updatePoste(id, poste, roomId, email));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void>deletePoste(@PathVariable Long id,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, @AuthenticationPrincipal String email){
        posteService.deletePoste(id, roomId, email);

        return ResponseEntity.noContent().build();
    }
}
