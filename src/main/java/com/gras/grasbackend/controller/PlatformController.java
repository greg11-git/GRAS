package com.gras.grasbackend.controller;

import com.gras.grasbackend.service.PlatformOverviewService;
import com.gras.grasbackend.service.PlatformRoomService;
import com.gras.grasbackend.service.PlatformOverviewService.PlatformSummary;
import com.gras.grasbackend.service.PlatformOverviewService.RoomPage;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/platform")
public class PlatformController {
    private final PlatformOverviewService overview;
    private final PlatformRoomService roomService;

    public PlatformController(PlatformOverviewService overview, PlatformRoomService roomService) {
        this.overview = overview;
        this.roomService = roomService;
    }

    @GetMapping("/summary")
    public PlatformSummary summary(Authentication authentication) {
        return overview.summary(authentication.getName());
    }

    @GetMapping("/rooms")
    public RoomPage rooms(Authentication authentication, @RequestParam(defaultValue = "0") int page) {
        return overview.listRooms(authentication.getName(), page);
    }

    @PostMapping("/rooms")
    public ResponseEntity<PlatformOverviewService.RoomListing> createRoom(
            Authentication authentication, @Valid @RequestBody CreateRoomRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(roomService.create(authentication.getName(), request.name()));
    }

    public record CreateRoomRequest(@NotBlank @Size(max = 120) String name) {}
}
