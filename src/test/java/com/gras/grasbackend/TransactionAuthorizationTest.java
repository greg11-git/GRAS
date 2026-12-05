package com.gras.grasbackend;

import com.gras.grasbackend.controller.TransactionController;
import com.gras.grasbackend.security.JwtAuthenticationFilter;
import com.gras.grasbackend.security.SecurityConfig;
import com.gras.grasbackend.repository.UserRepository;
import com.gras.grasbackend.service.JwtTokenService;
import com.gras.grasbackend.service.PaymentTransactionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TransactionController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class TransactionAuthorizationTest {
    @Autowired MockMvc mvc;
    @MockitoBean PaymentTransactionService payments;
    @MockitoBean JwtTokenService jwtTokenService;
    @MockitoBean UserRepository users;

    @Test
    @WithMockUser(roles = "USER")
    void roomHeaderIsRequiredForPayment() throws Exception {
        mvc.perform(post("/api/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sessionId\":1,\"montant\":1,\"modePaiement\":\"ESPECES\"}"))
                .andExpect(status().isBadRequest());
        verify(payments, never()).recordPayment(any(), any(), any());
    }

    @Test
    @WithMockUser(roles = "USER", username = "owner@example.test")
    void paymentIsPassedWithRoomForServiceAuthorization() throws Exception {
        mvc.perform(post("/api/transactions")
                        .header("X-GRAS-Room-ID", "4")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sessionId\":1,\"montant\":1,\"modePaiement\":\"ESPECES\"}"))
                .andExpect(status().isOk());
        verify(payments).recordPayment(any(), eq(4L), eq("owner@example.test"));
    }
}
