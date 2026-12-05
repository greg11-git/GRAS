package com.gras.grasbackend.security;

import com.gras.grasbackend.entity.Room;
import com.gras.grasbackend.entity.SubscriptionPayment;
import com.gras.grasbackend.repository.PosteRepository;
import com.gras.grasbackend.repository.RoomRepository;
import com.gras.grasbackend.repository.SubscriptionPaymentRepository;
import com.gras.grasbackend.service.AuditLogService;
import com.gras.grasbackend.service.ManualSubscriptionService;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ManualSubscriptionTest {
    private final PlatformAccessService platform = mock(PlatformAccessService.class);
    private final RoomAccessService roomAccess = mock(RoomAccessService.class);
    private final RoomRepository rooms = mock(RoomRepository.class);
    private final PosteRepository postes = mock(PosteRepository.class);
    private final SubscriptionPaymentRepository payments = mock(SubscriptionPaymentRepository.class);
    private final AuditLogService audit = mock(AuditLogService.class);
    private final ManualSubscriptionService service = new ManualSubscriptionService(
            platform, roomAccess, rooms, postes, payments, audit);

    @Test
    void onlyPlatformAdminCanDeclareSubscriptionPaid() {
        doThrow(new AccessDeniedException("denied")).when(platform).requirePlatformAdmin("owner@example.test");
        assertThrows(AccessDeniedException.class, () -> service.record("owner@example.test", 7L,
                LocalDate.now().withDayOfMonth(1), "MTN_MOMO", "ABC"));
        verifyNoInteractions(rooms, postes, payments);
    }

    @Test
    void amountComesFromCurrentPostCountAndCannotBeDuplicated() {
        Room room = new Room();
        room.setId(7L);
        room.setStatus("ACTIVE");
        when(rooms.findById(7L)).thenReturn(Optional.of(room));
        when(postes.countByRoom_Id(7L)).thenReturn(15L);
        when(payments.save(any())).thenAnswer(call -> {
            SubscriptionPayment payment = call.getArgument(0);
            payment.setId(11L);
            return payment;
        });

        LocalDate period = LocalDate.now().withDayOfMonth(1);
        var recorded = service.record("platform@example.test", 7L,
                period, "ORANGE_MONEY", "OM-123");

        assertEquals(new BigDecimal("7500"), recorded.amount());
        assertEquals("XAF", recorded.currency());
        verify(payments).save(argThat(payment -> payment.getAmount().compareTo(new BigDecimal("7500")) == 0));
        verify(audit).record(eq("platform@example.test"), eq(7L), eq("SUBSCRIPTION_PAYMENT_RECORDED"),
                eq("SUBSCRIPTION_PAYMENT"), eq(11L), any(), any());

        when(payments.existsByRoom_IdAndPeriodStart(7L, period)).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> service.record("platform@example.test", 7L,
                period, "ORANGE_MONEY", "OM-123"));
    }
}
