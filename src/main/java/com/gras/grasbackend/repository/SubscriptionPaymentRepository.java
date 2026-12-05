package com.gras.grasbackend.repository;

import com.gras.grasbackend.entity.SubscriptionPayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface SubscriptionPaymentRepository extends JpaRepository<SubscriptionPayment, Long> {
    boolean existsByRoom_IdAndPeriodStart(Long roomId, LocalDate periodStart);
    List<SubscriptionPayment> findAllByRoom_IdOrderByPeriodStartDesc(Long roomId);
    List<SubscriptionPayment> findTop50ByOrderByRecordedAtDesc();
    @Query("select coalesce(sum(p.amount), 0) from SubscriptionPayment p")
    BigDecimal sumAllReceived();
}
