package com.gras.grasbackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record PaymentRequest(
        @NotNull Long sessionId,
        @NotNull @Positive BigDecimal montant,
        @NotBlank @Size(max = 50) String modePaiement) {
}
