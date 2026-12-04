package com.gras.grasbackend.controller;

import com.gras.grasbackend.entity.DeviceCommand;
import com.gras.grasbackend.service.DeviceCommandService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/device-commands")
@PreAuthorize("hasRole('ADMIN')")
public class DeviceCommandController {

    private final DeviceCommandService service;

    public DeviceCommandController(DeviceCommandService service) {
        this.service = service;
    }

    @GetMapping
    public List<DeviceCommand> getAllCommands() {
        return service.getAllCommands();
    }

    @GetMapping("/{id}")
    public ResponseEntity<DeviceCommand> getCommand(@PathVariable Long id) {
        return service.getCommandById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<DeviceCommand> createCommand(@RequestBody DeviceCommand command) {
        return ResponseEntity.ok(service.createCommand(command));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCommand(@PathVariable Long id) {
        service.deleteCommand(id);
        return ResponseEntity.noContent().build();
    }
}
