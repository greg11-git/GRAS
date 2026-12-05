package com.gras.grasbackend.repository;

import com.gras.grasbackend.entity.PlatformAdmin;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlatformAdminRepository extends JpaRepository<PlatformAdmin, Long> {
    boolean existsByUser_EmailIgnoreCase(String email);
}
