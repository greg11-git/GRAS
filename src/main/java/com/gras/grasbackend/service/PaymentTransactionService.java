package com.gras.grasbackend.service;

import com.gras.grasbackend.dto.PaymentRequest;
import com.gras.grasbackend.entity.PaymentTransaction;
import com.gras.grasbackend.entity.Session;
import com.gras.grasbackend.entity.User;
import com.gras.grasbackend.exception.ResourceNotFoundException;
import com.gras.grasbackend.repository.PaymentTransactionRepository;
import com.gras.grasbackend.repository.SessionRepository;
import com.gras.grasbackend.repository.UserRepository;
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

    public PaymentTransactionService(
            PaymentTransactionRepository transactionRepository,
            SessionRepository sessionRepository,
            UserRepository userRepository) {
        this.transactionRepository = transactionRepository;
        this.sessionRepository = sessionRepository;
        this.userRepository = userRepository;
    }

    public List<PaymentTransaction> getAll() {
        return transactionRepository.findAll();
    }

    public List<PaymentTransaction> getBySession(Long sessionId) {
        return transactionRepository.findAllBySession_IdOrderByCreatedAtDesc(sessionId);
    }

    @Transactional
    public PaymentTransaction recordPayment(PaymentRequest request, String actorEmail) {
        Session session = sessionRepository.findByIdForUpdate(request.sessionId())
                .orElseThrow(() -> new ResourceNotFoundException("Session introuvable"));
        BigDecimal total = session.getPrixApplique();
        if (total == null && session.getTarif() != null) {
            total = session.getTarif().getPrix();
        }
        if (total == null || total.signum() < 0) {
            throw new IllegalStateException("La session n'a pas de prix applicable");
        }

        BigDecimal alreadyPaid = transactionRepository.sumPaidForSession(session.getId());
        if (alreadyPaid.add(request.montant()).compareTo(total) > 0) {
            throw new IllegalArgumentException("Le paiement dépasse le montant restant dû");
        }

        PaymentTransaction transaction = new PaymentTransaction();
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
        return transactionRepository.save(transaction);
    }
}
