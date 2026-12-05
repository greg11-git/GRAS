package com.gras.grasbackend.security;

import com.gras.grasbackend.repository.PlatformAdminRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

@Service
public class PlatformAccessService {
    private final PlatformAdminRepository admins;

    public PlatformAccessService(PlatformAdminRepository admins) {
        this.admins = admins;
    }

    public boolean isPlatformAdmin(String email) {
        return email != null && !email.isBlank() && admins.existsByUser_EmailIgnoreCase(email);
    }

    public void requirePlatformAdmin(String email) {
        if (!isPlatformAdmin(email)) {
            throw new AccessDeniedException("Accès réservé à l'administration de la plateforme");
        }
    }
}
