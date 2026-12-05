package com.gras.grasbackend;

import com.gras.grasbackend.repository.PaymentTransactionRepository;
import com.gras.grasbackend.repository.SessionRepository;
import com.gras.grasbackend.security.RoomAccessService;
import com.gras.grasbackend.security.RoomPermission;
import com.gras.grasbackend.service.DashboardService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DashboardRoomIsolationTest {
    private final SessionRepository sessions = mock(SessionRepository.class);
    private final PaymentTransactionRepository payments = mock(PaymentTransactionRepository.class);
    private final RoomAccessService access = mock(RoomAccessService.class);
    private final DashboardService service = new DashboardService(sessions, payments, access);

    @Test
    void totalsAreQueriedOnlyForAuthenticatedRoom() {
        LocalDate day = LocalDate.of(2026, 12, 5);
        LocalDateTime start = day.atStartOfDay();
        LocalDateTime end = day.plusDays(1).atStartOfDay();
        when(payments.sumPaidBetweenForRoom(3L, start, end)).thenReturn(new BigDecimal("2500"));
        when(sessions.countByRoom_Id(3L)).thenReturn(2L);

        var summary = service.getSummary(day, day, 3L, "owner@example.test");

        assertEquals(new BigDecimal("2500"), summary.revenue());
        verify(access).requirePermission("owner@example.test", 3L, RoomPermission.READ_DASHBOARD);
        verify(payments).sumPaidBetweenForRoom(3L, start, end);
        verify(payments).countByRoom_IdAndStatutAndPaidAtGreaterThanEqualAndPaidAtLessThan(
                3L, "PAYEE", start, end);
        verify(sessions).countByRoom_IdAndStatutIn(eq(3L), eq(List.of("EN_COURS", "EN_PAUSE")));
    }
}
