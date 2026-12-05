package com.gras.grasbackend.controller;

import com.gras.grasbackend.service.ManualSubscriptionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
public class SubscriptionController {
    private final ManualSubscriptionService subscriptions;
    public SubscriptionController(ManualSubscriptionService subscriptions) {
        this.subscriptions = subscriptions;
    }

    @GetMapping("/platform/subscriptions")
    public ManualSubscriptionService.SubscriptionOverview overview(Authentication authentication) {
        return subscriptions.overview(authentication.getName());
    }

    @PostMapping("/platform/rooms/{roomId}/subscription-payments")
    public ResponseEntity<ManualSubscriptionService.PaymentView> record(
            Authentication authentication, @PathVariable Long roomId,
            @Valid @RequestBody RecordPaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(subscriptions.record(authentication.getName(),
                roomId, request.periodStart(), request.method(), request.reference()));
    }

    @GetMapping("/rooms/subscription-payments")
    public ManualSubscriptionService.RoomSubscription roomPayments(
            Authentication authentication, @RequestHeader("X-GRAS-Room-ID") Long roomId) {
        return subscriptions.forRoom(authentication.getName(), roomId);
    }

    public record RecordPaymentRequest(@NotNull LocalDate periodStart, @NotBlank String method,
                                       @NotBlank @Size(max = 100) String reference) {}
}
