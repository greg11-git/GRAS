package com.gras.grasbackend.controller;

import com.gras.grasbackend.service.RoomTeamService;
import com.gras.grasbackend.service.RoomTeamService.TeamMember;
import com.gras.grasbackend.service.RoomTeamService.TeamUpdate;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final RoomTeamService team;

    public UserController(RoomTeamService team) {
        this.team = team;
    }

    @GetMapping
    public List<TeamMember> list(Authentication authentication,
                                 @RequestHeader("X-GRAS-Room-ID") Long roomId) {
        return team.list(authentication.getName(), roomId);
    }

    @GetMapping("/{id}")
    public TeamMember get(Authentication authentication,
                          @RequestHeader("X-GRAS-Room-ID") Long roomId,
                          @PathVariable Long id) {
        return team.get(authentication.getName(), roomId, id);
    }

    @PutMapping("/{id}")
    public TeamMember update(Authentication authentication,
                             @RequestHeader("X-GRAS-Room-ID") Long roomId,
                             @PathVariable Long id, @RequestBody TeamUpdate request) {
        return team.update(authentication.getName(), roomId, id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivate(Authentication authentication,
                                           @RequestHeader("X-GRAS-Room-ID") Long roomId,
                                           @PathVariable Long id) {
        team.deactivate(authentication.getName(), roomId, id);
        return ResponseEntity.noContent().build();
    }
}
