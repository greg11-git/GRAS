package com.gras.grasbackend.controller;

import com.gras.grasbackend.service.PlatformOverviewService;
import com.gras.grasbackend.service.PlatformOverviewService.PlatformSummary;
import com.gras.grasbackend.service.PlatformOverviewService.RoomListing;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/platform")
public class PlatformController {
    private final PlatformOverviewService overview;

    public PlatformController(PlatformOverviewService overview) {
        this.overview = overview;
    }

    @GetMapping("/summary")
    public PlatformSummary summary(Authentication authentication) {
        return overview.summary(authentication.getName());
    }

    @GetMapping("/rooms")
    public List<RoomListing> rooms(Authentication authentication) {
        return overview.listRooms(authentication.getName());
    }
}
