package com.gras.grasbackend.repository;

import com.gras.grasbackend.entity.PendingRegistration;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.Optional;

public interface PendingRegistrationRepository extends JpaRepository<PendingRegistration, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from PendingRegistration r where r.email = :email")
    Optional<PendingRegistration> findByEmailForUpdate(@Param("email") String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from PendingRegistration r where r.tokenHash = :hash")
    Optional<PendingRegistration> findByTokenHashForUpdate(@Param("hash") String hash);

    @Modifying
    @Query("delete from PendingRegistration r where r.expiresAt < :cutoff")
    int deleteExpiredBefore(@Param("cutoff") LocalDateTime cutoff);
}
