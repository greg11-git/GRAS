package com.gras.grasbackend;

import com.gras.grasbackend.dto.PaymentRequest;
import com.gras.grasbackend.entity.Session;
import com.gras.grasbackend.repository.PaymentTransactionRepository;
import com.gras.grasbackend.repository.SessionRepository;
import com.gras.grasbackend.repository.UserRepository;
import com.gras.grasbackend.service.PaymentTransactionService;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PaymentIntegrityTest {
    @Test
    void negativeAmountIsRejectedByRequestValidation() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var request = new PaymentRequest(1L, new BigDecimal("-1"), "ESPECES");
            assertFalse(factory.getValidator().validate(request).isEmpty());
        }
    }

    @Test
    void paymentCannotExceedServerSideSessionBalance() {
        var transactions = mock(PaymentTransactionRepository.class);
        var sessions = mock(SessionRepository.class);
        var users = mock(UserRepository.class);
        var session = new Session();
        session.setId(1L);
        session.setPrixApplique(new BigDecimal("100"));
        when(sessions.findByIdForUpdate(1L)).thenReturn(Optional.of(session));
        when(transactions.sumPaidForSession(1L)).thenReturn(new BigDecimal("90"));

        var service = new PaymentTransactionService(transactions, sessions, users);
        var request = new PaymentRequest(1L, new BigDecimal("20"), "ESPECES");
        assertThrows(IllegalArgumentException.class, () -> service.recordPayment(request, "admin@example.invalid"));
        verify(transactions, never()).save(any());
    }
}
