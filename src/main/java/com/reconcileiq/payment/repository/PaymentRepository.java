
package com.reconcileiq.payment.repository;

import com.reconcileiq.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    List<Payment> findByBusinessAccountId(UUID businessAccountId);

    List<Payment> findByBusinessAccountIdAndStatus(
            UUID businessAccountId, String status);

    Optional<Payment> findByBusinessAccountIdAndRazorpayPaymentId(
            UUID businessAccountId, String razorpayPaymentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT p FROM Payment p
        WHERE p.businessAccountId = :businessAccountId
        AND p.id = :paymentId
    """)
    Optional<Payment> findForUpdate(
        @Param("businessAccountId") UUID businessAccountId,
        @Param("paymentId") UUID paymentId
);
}
