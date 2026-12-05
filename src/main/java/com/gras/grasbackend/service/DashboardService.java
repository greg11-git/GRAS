package com.gras.grasbackend.service;

import com.gras.grasbackend.dto.DashboardSummary;
import com.gras.grasbackend.repository.PaymentTransactionRepository;
import com.gras.grasbackend.repository.SessionRepository;
import com.gras.grasbackend.security.RoomAccessService;
import com.gras.grasbackend.security.RoomPermission;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class DashboardService {

    private final SessionRepository sessionRepository;
    private final PaymentTransactionRepository transactionRepository;
    private final RoomAccessService roomAccess;

    public DashboardService(
            SessionRepository sessionRepository,
            PaymentTransactionRepository transactionRepository,
            RoomAccessService roomAccess) {
        this.sessionRepository = sessionRepository;
        this.transactionRepository = transactionRepository;
        this.roomAccess = roomAccess;
    }

    public DashboardSummary getSummary(LocalDate from, LocalDate to, Long roomId, String email) {
        roomAccess.requirePermission(email, roomId, RoomPermission.READ_DASHBOARD);
        LocalDate endDate = to == null ? LocalDate.now() : to;
        LocalDate startDate = from == null ? endDate : from;
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("La date de début doit précéder la date de fin");
        }

        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime endExclusive = endDate.plusDays(1).atStartOfDay();
        BigDecimal revenue = transactionRepository.sumPaidBetweenForRoom(roomId, start, endExclusive);
        long paymentCount = transactionRepository.countByRoom_IdAndStatutAndPaidAtGreaterThanEqualAndPaidAtLessThan(
                roomId, "PAYEE", start, endExclusive);
        long activeSessions = sessionRepository.countByRoom_IdAndStatutIn(roomId, List.of("EN_COURS", "EN_PAUSE"));

        return new DashboardSummary(
                startDate,
                endDate,
                activeSessions,
                sessionRepository.countByRoom_Id(roomId),
                paymentCount,
                revenue == null ? BigDecimal.ZERO : revenue);
    }
}
