package com.gras.grasbackend.security;

import com.gras.grasbackend.entity.Room;
import com.gras.grasbackend.repository.PaymentTransactionRepository;
import com.gras.grasbackend.repository.RoomMembershipRepository;
import com.gras.grasbackend.repository.RoomRepository;
import com.gras.grasbackend.repository.SessionRepository;
import com.gras.grasbackend.service.PlatformOverviewService;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.mockito.ArgumentCaptor;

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
        when(rooms.count()).thenReturn(1L);
        when(rooms.countByStatus("ACTIVE")).thenReturn(1L);
        when(sessions.count()).thenReturn(9L);
        when(payments.sumAllPaid()).thenReturn(new BigDecimal("12500"));

        var summary = overview.summary("platform@example.test");

        assertEquals(1, summary.activeRooms());
        assertEquals(9, summary.totalSessions());
        assertEquals(new BigDecimal("12500"), summary.declaredRoomReceipts());
        verify(rooms, never()).findAll();
    }

    @Test
    void roomListingIsLimitedToRequestedPage() {
        Room room = new Room();
        room.setId(7L);
        room.setName("Salle A");
        when(rooms.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(room)));
        when(memberships.findAllByRoom_IdInAndRole(List.of(7L), "OWNER")).thenReturn(List.of());

        var result = overview.listRooms("platform@example.test", 0);

        assertEquals(1, result.items().size());
        assertEquals("Salle A", result.items().get(0).name());
        ArgumentCaptor<Pageable> pageRequest = ArgumentCaptor.forClass(Pageable.class);
        verify(rooms).findAll(pageRequest.capture());
        assertEquals(50, pageRequest.getValue().getPageSize());
        assertEquals(0, pageRequest.getValue().getPageNumber());
        verify(rooms, never()).findAll();
    }
}
