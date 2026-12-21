
package com.reconcileiq.payment.repository;

import com.reconcileiq.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    List<Payment> findByBusinessAccountId(UUID businessAccountId);

    List<Payment> findByBusinessAccountIdAndStatus(
            UUID businessAccountId, String status);

    Optional<Payment> findByBusinessAccountIdAndRazorpayPaymentId(
            UUID businessAccountId, String razorpayPaymentId);
}
