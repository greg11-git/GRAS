package com.gras.grasbackend.service;

import com.gras.grasbackend.dto.PaymentRequest;
import com.gras.grasbackend.entity.PaymentTransaction;
import com.gras.grasbackend.entity.Session;
import com.gras.grasbackend.entity.User;
import com.gras.grasbackend.exception.ResourceNotFoundException;
import com.gras.grasbackend.repository.PaymentTransactionRepository;
import com.gras.grasbackend.repository.SessionRepository;
import com.gras.grasbackend.repository.UserRepository;
import com.gras.grasbackend.security.RoomAccessService;
import com.gras.grasbackend.security.RoomPermission;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class PaymentTransactionService {

    private final PaymentTransactionRepository transactionRepository;
    private final SessionRepository sessionRepository;
    private final UserRepository userRepository;
    private final RoomAccessService roomAccess;
    private final AuditLogService audit;

    public PaymentTransactionService(
            PaymentTransactionRepository transactionRepository,
            SessionRepository sessionRepository,
            UserRepository userRepository,
            RoomAccessService roomAccess, AuditLogService audit) {
        this.transactionRepository = transactionRepository;
        this.sessionRepository = sessionRepository;
        this.userRepository = userRepository;
        this.roomAccess = roomAccess;
        this.audit = audit;
    }

    public List<PaymentTransaction> getAll(Long roomId, String actorEmail) {
        roomAccess.requirePermission(actorEmail, roomId, RoomPermission.READ_PAYMENTS);
        return transactionRepository.findAllByRoom_IdOrderByCreatedAtDesc(roomId);
    }

    public List<PaymentTransaction> getBySession(Long sessionId, Long roomId, String actorEmail) {
        roomAccess.requirePermission(actorEmail, roomId, RoomPermission.READ_PAYMENTS);
        if (sessionRepository.findByIdAndRoom_Id(sessionId, roomId).isEmpty()) {
            throw new ResourceNotFoundException("Session introuvable");
        }
        return transactionRepository.findAllByRoom_IdAndSession_IdOrderByCreatedAtDesc(roomId, sessionId);
    }

    @Transactional
    public PaymentTransaction recordPayment(PaymentRequest request, Long roomId, String actorEmail) {
        var room = roomAccess.requirePermission(actorEmail, roomId, RoomPermission.RECORD_PAYMENTS);
        Session session = sessionRepository.findByIdAndRoom_IdForUpdate(request.sessionId(), roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Session introuvable"));
        BigDecimal total = session.getPrixApplique();
        if (total == null && session.getTarif() != null) {
            total = session.getTarif().getPrix();
        }
        if (total == null || total.signum() < 0) {
            throw new IllegalStateException("La session n'a pas de prix applicable");
        }

        BigDecimal alreadyPaid = transactionRepository.sumPaidForSessionAndRoom(session.getId(), roomId);
        if (alreadyPaid.add(request.montant()).compareTo(total) > 0) {
            throw new IllegalArgumentException("Le paiement dépasse le montant restant dû");
        }

        PaymentTransaction transaction = new PaymentTransaction();
        transaction.setRoom(room);
        transaction.setSession(session);
        transaction.setMontant(request.montant());
        transaction.setModePaiement(request.modePaiement().strip().toUpperCase());
        transaction.setStatut("PAYEE");
        transaction.setPaidAt(LocalDateTime.now());
        transaction.setCreatedAt(LocalDateTime.now());
        if (actorEmail != null && !actorEmail.isBlank()) {
            User actor = userRepository.findByEmailIgnoreCase(actorEmail)
                    .orElseThrow(() -> new IllegalStateException("Utilisateur connecté introuvable"));
            transaction.setCreatedBy(actor);
        }
        PaymentTransaction saved = transactionRepository.save(transaction);
        audit.record(actorEmail, roomId, "ROOM_PAYMENT_RECORDED", "PAYMENT_TRANSACTION",
                saved.getId(), "paid=" + alreadyPaid, "paid=" + alreadyPaid.add(request.montant())
                        + ";mode=" + transaction.getModePaiement());
        return saved;
    }
}
