package com.gras.grasbackend.controller;

import com.gras.grasbackend.entity.Device;
import com.gras.grasbackend.service.DeviceService;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/devices")
public class DeviceController {
    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService){
        this.deviceService = deviceService;
    }

    @GetMapping
    public ResponseEntity<List<Device>>getAllDevices(@RequestHeader("X-GRAS-Room-ID") Long roomId,
            Authentication authentication){
        return ResponseEntity.ok(deviceService.getAllDevices(roomId, authentication.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Device>getDeviceById(@PathVariable Long id,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, Authentication authentication){

        return deviceService.getDeviceById(id, roomId, authentication.getName())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Device>createDevice(@RequestBody Device device,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, Authentication authentication){
        return ResponseEntity.ok(deviceService.createDevice(device, roomId, authentication.getName()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Device> updateDevice(@PathVariable Long id, @RequestBody Device device,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, Authentication authentication) {
        return ResponseEntity.ok(deviceService.updateDevice(id, device, roomId, authentication.getName()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void>deleteDevice(@PathVariable Long id,
            @RequestHeader("X-GRAS-Room-ID") Long roomId, Authentication authentication){
        deviceService.deleteDevice(id, roomId, authentication.getName());

        return ResponseEntity.noContent().build();
    }
}
