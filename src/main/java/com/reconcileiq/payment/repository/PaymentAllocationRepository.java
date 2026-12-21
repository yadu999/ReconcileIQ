
package com.reconcileiq.payment.repository;

import com.reconcileiq.payment.entity.PaymentAllocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PaymentAllocationRepository
        extends JpaRepository<PaymentAllocation, UUID> {

    List<PaymentAllocation> findByBusinessAccountId(UUID businessAccountId);

    List<PaymentAllocation> findByPaymentId(UUID paymentId);

    List<PaymentAllocation> findByOrderId(UUID orderId);
}
