package com.gras.grasbackend.security;

import com.gras.grasbackend.entity.Room;
import com.gras.grasbackend.repository.PaymentTransactionRepository;
import com.gras.grasbackend.repository.RoomMembershipRepository;
import com.gras.grasbackend.repository.RoomRepository;
import com.gras.grasbackend.repository.SessionRepository;
import com.gras.grasbackend.service.PlatformOverviewService;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class PlatformOverviewIsolationTest {
    private final PlatformAccessService access = mock(PlatformAccessService.class);
    private final RoomRepository rooms = mock(RoomRepository.class);
    private final RoomMembershipRepository memberships = mock(RoomMembershipRepository.class);
    private final SessionRepository sessions = mock(SessionRepository.class);
    private final PaymentTransactionRepository payments = mock(PaymentTransactionRepository.class);
    private final PlatformOverviewService overview = new PlatformOverviewService(access, rooms, memberships, sessions, payments);

    @Test
    void roomOwnerCannotReadPlatformOverview() {
        doThrow(new AccessDeniedException("denied")).when(access).requirePlatformAdmin("owner@example.test");
        assertThrows(AccessDeniedException.class, () -> overview.summary("owner@example.test"));
        verifyNoInteractions(rooms, memberships, sessions, payments);
    }

    @Test
    void platformRevenueIsNotFabricatedFromRoomTakings() {
        Room active = new Room();
        active.setId(7L);
        active.setStatus("ACTIVE");
        when(rooms.findAll()).thenReturn(List.of(active));
        when(sessions.count()).thenReturn(9L);
        when(payments.sumAllPaid()).thenReturn(new BigDecimal("12500"));

        var summary = overview.summary("platform@example.test");

        assertEquals(1, summary.activeRooms());
        assertEquals(9, summary.totalSessions());
        assertEquals(new BigDecimal("12500"), summary.declaredRoomReceipts());
    }
}
