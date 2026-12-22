
package com.reconcileiq.payment.repository;

import com.reconcileiq.payment.entity.PaymentAllocation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface PaymentAllocationRepository
        extends JpaRepository<PaymentAllocation, UUID> {

    List<PaymentAllocation> findByBusinessAccountId(UUID businessAccountId);

    List<PaymentAllocation> findByPaymentId(UUID paymentId);

    List<PaymentAllocation> findByOrderId(UUID orderId);

    boolean existsByPaymentIdAndOrderId(UUID paymentId, UUID orderId);

    @Query("""
        SELECT COALESCE(SUM(a.allocatedAmount), 0)
        FROM PaymentAllocation a
        WHERE a.businessAccountId = :businessAccountId
          AND a.orderId = :orderId
        """)
    BigDecimal getTotalAllocated(
            @Param("businessAccountId") UUID businessAccountId,
            @Param("orderId") UUID orderId
    );
}
