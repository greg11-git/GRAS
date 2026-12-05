package com.gras.grasbackend.controller;

import com.gras.grasbackend.dto.PaymentRequest;
import com.gras.grasbackend.entity.PaymentTransaction;
import com.gras.grasbackend.service.PaymentTransactionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {

    private final PaymentTransactionService service;

    public TransactionController(PaymentTransactionService service) {
        this.service = service;
    }

    @GetMapping
    public List<PaymentTransaction> getAll(@RequestHeader("X-GRAS-Room-ID") Long roomId,
            Authentication authentication) {
        return service.getAll(roomId, authentication.getName());
    }

    @GetMapping("/session/{sessionId}")
    public List<PaymentTransaction> getForSession(@PathVariable Long sessionId,
            @RequestHeader("X-GRAS-Room-ID") Long roomId,
            Authentication authentication) {
        return service.getBySession(sessionId, roomId, authentication.getName());
    }

    @PostMapping
    public ResponseEntity<PaymentTransaction> recordPayment(
            @Valid @RequestBody PaymentRequest request,
            @RequestHeader("X-GRAS-Room-ID") Long roomId,
            Authentication authentication) {
        return ResponseEntity.ok(service.recordPayment(request, roomId, authentication.getName()));
    }
}
