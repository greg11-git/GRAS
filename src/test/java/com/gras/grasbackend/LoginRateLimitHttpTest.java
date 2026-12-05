package com.gras.grasbackend;

import com.gras.grasbackend.controller.AuthController;
import com.gras.grasbackend.repository.UserRepository;
import com.gras.grasbackend.security.JwtAuthenticationFilter;
import com.gras.grasbackend.security.LoginAttemptLimiter;
import com.gras.grasbackend.security.SecurityConfig;
import com.gras.grasbackend.security.RoomAccessService;
import com.gras.grasbackend.security.PlatformAccessService;
import com.gras.grasbackend.service.AuthService;
import com.gras.grasbackend.service.JwtTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, LoginAttemptLimiter.class})
class LoginRateLimitHttpTest {
    @Autowired MockMvc mvc;
    @MockitoBean AuthService auth;
    @MockitoBean JwtTokenService jwtTokenService;
    @MockitoBean UserRepository users;
    @MockitoBean RoomAccessService rooms;
    @MockitoBean PlatformAccessService platformAccess;

    @Test
    void eleventhFailureFromSameAddressIsThrottled() throws Exception {
        when(auth.login(any())).thenThrow(new BadCredentialsException("Identifiants invalides"));
        for (int i = 0; i < 10; i++) {
            mvc.perform(post("/api/auth/login")
                            .with(request -> { request.setRemoteAddr("192.0.2.10"); return request; })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"user@example.com\",\"password\":\"wrong\"}"))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/auth/login")
                        .with(request -> { request.setRemoteAddr("192.0.2.10"); return request; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"user@example.com\",\"password\":\"wrong\"}"))
                .andExpect(status().isTooManyRequests());
        verify(auth, times(10)).login(any());
    }
}
