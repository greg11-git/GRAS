package com.gras.grasbackend.service;

import com.gras.grasbackend.dto.DashboardSummary;
import com.gras.grasbackend.repository.PaymentTransactionRepository;
import com.gras.grasbackend.repository.SessionRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class DashboardService {

    private final SessionRepository sessionRepository;
    private final PaymentTransactionRepository transactionRepository;

    public DashboardService(
            SessionRepository sessionRepository,
            PaymentTransactionRepository transactionRepository) {
        this.sessionRepository = sessionRepository;
        this.transactionRepository = transactionRepository;
    }

    public DashboardSummary getSummary(LocalDate from, LocalDate to) {
        LocalDate endDate = to == null ? LocalDate.now() : to;
        LocalDate startDate = from == null ? endDate : from;
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("La date de début doit précéder la date de fin");
        }

        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime endExclusive = endDate.plusDays(1).atStartOfDay();
        BigDecimal revenue = transactionRepository.sumPaidBetween(start, endExclusive);
        long paymentCount = transactionRepository.countByStatutAndPaidAtGreaterThanEqualAndPaidAtLessThan(
                "PAYEE", start, endExclusive);
        long activeSessions = sessionRepository.countByStatutIn(List.of("EN_COURS", "EN_PAUSE"));

        return new DashboardSummary(
                startDate,
                endDate,
                activeSessions,
                sessionRepository.count(),
                paymentCount,
                revenue == null ? BigDecimal.ZERO : revenue);
    }
}
