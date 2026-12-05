package com.gras.grasbackend;

import com.gras.grasbackend.dto.PaymentRequest;
import com.gras.grasbackend.repository.PaymentTransactionRepository;
import com.gras.grasbackend.repository.SessionRepository;
import com.gras.grasbackend.repository.UserRepository;
import com.gras.grasbackend.security.RoomAccessService;
import com.gras.grasbackend.security.RoomPermission;
import com.gras.grasbackend.service.PaymentTransactionService;
import com.gras.grasbackend.service.AuditLogService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.ArgumentMatchers.any;

class PaymentRoomIsolationTest {
    private final PaymentTransactionRepository payments = mock(PaymentTransactionRepository.class);
    private final SessionRepository sessions = mock(SessionRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final RoomAccessService access = mock(RoomAccessService.class);
    private final AuditLogService audit = mock(AuditLogService.class);
    private final PaymentTransactionService service = new PaymentTransactionService(payments, sessions, users, access, audit);

    @Test
    void paymentCannotTargetAnotherRoomsSessionId() {
        when(sessions.findByIdAndRoom_IdForUpdate(23L, 4L)).thenReturn(Optional.empty());
        var request = new PaymentRequest(23L, new BigDecimal("1000"), "ESPECES");

        assertThrows(RuntimeException.class,
                () -> service.recordPayment(request, 4L, "owner@example.test"));

        verify(access).requirePermission("owner@example.test", 4L, RoomPermission.RECORD_PAYMENTS);
        verify(sessions).findByIdAndRoom_IdForUpdate(23L, 4L);
        verify(payments, never()).save(any());
        verifyNoInteractions(audit);
    }
}
