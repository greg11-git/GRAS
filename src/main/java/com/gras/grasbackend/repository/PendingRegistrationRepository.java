package com.gras.grasbackend.repository;

import com.gras.grasbackend.entity.PendingRegistration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.Optional;

public interface PendingRegistrationRepository extends JpaRepository<PendingRegistration, Long> {
    @Query(value = "select * from pending_registrations where email = :email for update", nativeQuery = true)
    Optional<PendingRegistration> findByEmailForUpdate(@Param("email") String email);

    @Query(value = "select * from pending_registrations where token_hash = :hash for update", nativeQuery = true)
    Optional<PendingRegistration> findByTokenHashForUpdate(@Param("hash") String hash);

    @Modifying
    @Query("delete from PendingRegistration r where r.expiresAt < :cutoff")
    int deleteExpiredBefore(@Param("cutoff") LocalDateTime cutoff);
}
