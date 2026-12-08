package com.gras.grasbackend;

import com.gras.grasbackend.repository.RoomMembershipRepository;
import com.gras.grasbackend.repository.RoomRepository;
import com.gras.grasbackend.repository.UserRepository;
import com.gras.grasbackend.service.RegistrationMailer;
import com.gras.grasbackend.service.SelfRegistrationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import org.mockito.ArgumentCaptor;

@SpringBootTest
class SelfRegistrationIntegrationTest {
    @Autowired SelfRegistrationService registrations;
    @Autowired UserRepository users;
    @Autowired RoomRepository rooms;
    @Autowired RoomMembershipRepository memberships;
    @MockitoBean RegistrationMailer mailer;

    @Test
    void codeFromEmailCreatesOnlyOneOwnerRoomAndCanNotBeReused() {
        String email = "signup-" + UUID.randomUUID() + "@example.test";
        var started = registrations.start(email);
        ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
        verify(mailer).sendCode(eq(email), code.capture());
        assertTrue(users.findByEmailIgnoreCase(email).isEmpty());

        var created = registrations.complete(started.token(), code.getValue(), "Owner",
                "strong-password", "Salle test");

        assertEquals(email, created.email());
        assertEquals("Salle test", rooms.findById(created.roomId()).orElseThrow().getName());
        assertEquals("OWNER", memberships.findByUser_EmailIgnoreCaseAndRoom_Id(email, created.roomId())
                .orElseThrow().getRole());
        assertThrows(IllegalStateException.class, () -> registrations.complete(started.token(),
                code.getValue(), "Owner", "strong-password", "Autre salle"));
    }
}
