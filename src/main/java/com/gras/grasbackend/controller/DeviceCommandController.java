package com.gras.grasbackend.controller;

import com.gras.grasbackend.entity.DeviceCommand;
import com.gras.grasbackend.service.DeviceCommandService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.List;

@RestController
@RequestMapping("/api/device-commands")
public class DeviceCommandController {

    private final DeviceCommandService service;

    public DeviceCommandController(DeviceCommandService service) {
        this.service = service;
    }

    @GetMapping
    public List<DeviceCommand> getAllCommands(@RequestHeader("X-GRAS-Room-ID") Long roomId,
            Authentication authentication) {
        return service.getAllCommands(roomId, authentication.getName());
    }

    @GetMapping("/{id}")
    public ResponseEntity<DeviceCommand> getCommand(@PathVariable Long id,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, Authentication authentication) {
        return service.getCommandById(id, roomId, authentication.getName())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<DeviceCommand> createCommand(@RequestBody DeviceCommand command,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, Authentication authentication) {
        return ResponseEntity.ok(service.createCommand(command, roomId, authentication.getName()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCommand(@PathVariable Long id,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, Authentication authentication) {
        service.deleteCommand(id, roomId, authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
