package com.gras.grasbackend.service;

import com.gras.grasbackend.entity.Room;
import com.gras.grasbackend.entity.SubscriptionPayment;
import com.gras.grasbackend.repository.PosteRepository;
import com.gras.grasbackend.repository.RoomRepository;
import com.gras.grasbackend.repository.SubscriptionPaymentRepository;
import com.gras.grasbackend.security.PlatformAccessService;
import com.gras.grasbackend.security.RoomAccessService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class ManualSubscriptionService {
    private final PlatformAccessService platform;
    private final RoomAccessService roomAccess;
    private final RoomRepository rooms;
    private final PosteRepository postes;
    private final SubscriptionPaymentRepository payments;
    private final AuditLogService audit;

    public ManualSubscriptionService(PlatformAccessService platform, RoomAccessService roomAccess,
            RoomRepository rooms, PosteRepository postes, SubscriptionPaymentRepository payments,
            AuditLogService audit) {
        this.platform = platform;
        this.roomAccess = roomAccess;
        this.rooms = rooms;
        this.postes = postes;
        this.payments = payments;
        this.audit = audit;
    }

    @Transactional
    public PaymentView record(String actorEmail, Long roomId, LocalDate periodStart,
                              String method, String reference) {
        platform.requirePlatformAdmin(actorEmail);
        if (periodStart == null || periodStart.getDayOfMonth() != 1
                || periodStart.isBefore(LocalDate.now().minusYears(2))
                || periodStart.isAfter(LocalDate.now().plusMonths(1))) {
            throw new IllegalArgumentException("Le mois d'abonnement est invalide");
        }
        if (method == null || !Set.of("MTN_MOMO", "ORANGE_MONEY", "CASH", "BANK_TRANSFER").contains(method)) {
            throw new IllegalArgumentException("Mode de paiement invalide");
        }
        if (reference == null || reference.isBlank() || reference.length() > 100) {
            throw new IllegalArgumentException("Une référence de règlement est obligatoire");
        }
        Room room = rooms.findById(roomId)
                .orElseThrow(() -> new AccessDeniedException("Salle introuvable"));
        if (!"ACTIVE".equals(room.getStatus())) {
            throw new IllegalStateException("La salle doit être active pour enregistrer un abonnement");
        }
        if (payments.existsByRoom_IdAndPeriodStart(roomId, periodStart)) {
            throw new IllegalStateException("Ce mois d'abonnement est déjà réglé");
        }
        long postCount = postes.countByRoom_Id(roomId);
        BigDecimal amount = BigDecimal.valueOf(5_000L + Math.max(0L, postCount - 10L) * 500L);
        SubscriptionPayment payment = new SubscriptionPayment();
        payment.setRoom(room);
        payment.setPeriodStart(periodStart);
        payment.setPeriodEnd(periodStart.plusMonths(1));
        payment.setAmount(amount);
        payment.setCurrency("XAF");
        payment.setPaymentMethod(method);
        payment.setExternalReference(reference.strip());
        payment.setRecordedBy(actorEmail);
        payment.setRecordedAt(LocalDateTime.now());
        SubscriptionPayment saved = payments.save(payment);
        audit.record(actorEmail, roomId, "SUBSCRIPTION_PAYMENT_RECORDED", "SUBSCRIPTION_PAYMENT",
                saved.getId(), null, amount + " XAF / " + periodStart);
        return toView(saved);
    }

    @Transactional(readOnly = true)
    public SubscriptionOverview overview(String actorEmail) {
        platform.requirePlatformAdmin(actorEmail);
        BigDecimal revenue = payments.sumAllReceived();
        return new SubscriptionOverview(revenue == null ? BigDecimal.ZERO : revenue,
                payments.findTop50ByOrderByRecordedAtDesc().stream().map(ManualSubscriptionService::toView).toList());
    }

    @Transactional(readOnly = true)
    public RoomSubscription forRoom(String actorEmail, Long roomId) {
        Room room = roomAccess.requireOwner(actorEmail, roomId);
        return new RoomSubscription(room.getTrialEndsAt(),
                payments.findAllByRoom_IdOrderByPeriodStartDesc(roomId).stream()
                        .map(ManualSubscriptionService::toView).toList());
    }

    private static PaymentView toView(SubscriptionPayment payment) {
        return new PaymentView(payment.getId(), payment.getRoom().getId(), payment.getRoom().getName(),
                payment.getPeriodStart(), payment.getPeriodEnd(), payment.getAmount(),
                payment.getCurrency(), payment.getPaymentMethod(), payment.getExternalReference(),
                payment.getRecordedAt());
    }

    public record PaymentView(Long id, Long roomId, String roomName, LocalDate periodStart,
                              LocalDate periodEnd, BigDecimal amount, String currency,
                              String paymentMethod, String reference, LocalDateTime recordedAt) {}
    public record SubscriptionOverview(BigDecimal revenue, List<PaymentView> recentPayments) {}
    public record RoomSubscription(LocalDateTime trialEndsAt, List<PaymentView> payments) {}
}
