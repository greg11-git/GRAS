package com.gras.grasbackend.repository;

import com.gras.grasbackend.entity.PaymentTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {

    List<PaymentTransaction> findAllBySession_IdOrderByCreatedAtDesc(Long sessionId);
    List<PaymentTransaction> findAllByRoom_IdOrderByCreatedAtDesc(Long roomId);
    List<PaymentTransaction> findAllByRoom_IdAndSession_IdOrderByCreatedAtDesc(Long roomId, Long sessionId);

    long countByRoom_IdAndStatutAndPaidAtGreaterThanEqualAndPaidAtLessThan(
            Long roomId, String statut, LocalDateTime from, LocalDateTime to);

    @Query("select coalesce(sum(t.montant), 0) from PaymentTransaction t "
            + "where t.room.id = :roomId and t.session.id = :sessionId and t.statut = 'PAYEE'")
    BigDecimal sumPaidForSessionAndRoom(@Param("sessionId") Long sessionId,
            @Param("roomId") Long roomId);

    @Query("select coalesce(sum(t.montant), 0) from PaymentTransaction t "
            + "where t.room.id = :roomId and t.statut = 'PAYEE' "
            + "and t.paidAt >= :from and t.paidAt < :to")
    BigDecimal sumPaidBetweenForRoom(@Param("roomId") Long roomId,
            @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select coalesce(sum(t.montant), 0) from PaymentTransaction t where t.statut = 'PAYEE'")
    BigDecimal sumAllPaid();
}
