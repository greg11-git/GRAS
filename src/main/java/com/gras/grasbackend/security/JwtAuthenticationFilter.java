package com.gras.grasbackend.security;

import com.gras.grasbackend.entity.User;
import com.gras.grasbackend.repository.UserRepository;
import com.gras.grasbackend.service.JwtTokenService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenService tokenService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JwtTokenService tokenService, UserRepository userRepository) {
        this.tokenService = tokenService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            String subject = tokenService.getValidSubject(authorization.substring(7).trim());
            if (subject != null) {
                userRepository.findWithRoleByEmailIgnoreCase(subject)
                        .filter(this::isActive)
                        .ifPresent(user -> {
                            String roleName = user.getRole() == null ? "USER" : user.getRole().getNom();
                            String authority = roleName.toUpperCase(Locale.ROOT).startsWith("ROLE_")
                                    ? roleName.toUpperCase(Locale.ROOT)
                                    : "ROLE_" + roleName.toUpperCase(Locale.ROOT);
                            UsernamePasswordAuthenticationToken authentication =
                                    new UsernamePasswordAuthenticationToken(
                                            user.getEmail(), null, List.of(new SimpleGrantedAuthority(authority)));
                            SecurityContextHolder.getContext().setAuthentication(authentication);
                        });
            }
        }
        filterChain.doFilter(request, response);
    }

    private boolean isActive(User user) {
        return user.getActif() == null || user.getActif() > 0;
    }
}
