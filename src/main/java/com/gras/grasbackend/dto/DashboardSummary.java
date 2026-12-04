package com.gras.grasbackend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DashboardSummary(
        LocalDate from,
        LocalDate to,
        long activeSessions,
        long totalSessions,
        long paymentsReceived,
        BigDecimal revenue) {
}
