
package com.reconcileiq.reconciliation.service;

import com.reconcileiq.order.entity.CustomerOrder;
import com.reconcileiq.order.repository.CustomerOrderRepository;

import com.reconcileiq.payment.entity.Payment;
import com.reconcileiq.payment.entity.PaymentAllocation;
import com.reconcileiq.payment.repository.PaymentAllocationRepository;
import com.reconcileiq.payment.repository.PaymentRepository;

import com.reconcileiq.reconciliation.entity.ReconciliationException;
import com.reconcileiq.reconciliation.repository.ReconciliationExceptionRepository;

import com.reconcileiq.ledger.service.JournalPostingService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ReconciliationPaymentService {

    private final PaymentRepository paymentRepository;
    private final CustomerOrderRepository orderRepository;
    private final PaymentAllocationRepository allocationRepository;
    private final ReconciliationExceptionRepository exceptionRepository;
    private final JournalPostingService journalPostingService;

    public ReconciliationPaymentService(
            PaymentRepository paymentRepository,
            CustomerOrderRepository orderRepository,
            PaymentAllocationRepository allocationRepository,
            ReconciliationExceptionRepository exceptionRepository,
            JournalPostingService journalPostingService) {

        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.allocationRepository = allocationRepository;
        this.exceptionRepository = exceptionRepository;
        this.journalPostingService = journalPostingService;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public String processPayment(
            UUID businessAccountId,
            UUID paymentId,
            UUID reconciliationRunId) {

        // Lock the payment inside this transaction.
        Payment payment = paymentRepository.findForUpdate(
                businessAccountId,
                paymentId
        ).orElseThrow(() ->
                new IllegalStateException(
                        "Payment disappeared during reconciliation: "
                                + paymentId
                )
        );

        // A payment without a Razorpay order ID cannot be matched.
        if (payment.getRazorpayOrderId() == null
                || payment.getRazorpayOrderId().isBlank()) {

            createException(
                    payment, null, reconciliationRunId,
                    "UNMATCHED_PAYMENT",
                    null, payment.getAmount(),
                    "Payment does not contain a Razorpay order ID."
            );

            return "UNMATCHED_PAYMENT";
        }

        // Lock the order to prevent concurrent over-allocation.
        CustomerOrder order = orderRepository.findForUpdate(
                businessAccountId,
                payment.getRazorpayOrderId()
        ).orElse(null);

        if (order == null) {

            createException(
                    payment, null, reconciliationRunId,
                    "UNMATCHED_PAYMENT",
                    null, payment.getAmount(),
                    "No order found for this Razorpay order ID."
            );

            return "UNMATCHED_PAYMENT";
        }

        // Check currency before any allocation.
        if (!payment.getCurrency().equalsIgnoreCase(order.getCurrency())) {

            createException(
                    payment, order, reconciliationRunId,
                    "CURRENCY_MISMATCH",
                    order.getTotalAmount(), payment.getAmount(),
                    "Payment currency does not match order currency."
            );

            return "CURRENCY_MISMATCH";
        }

        // Refunded payments require a separate refund workflow.
        if (payment.getRefundedAmount() != null
                && payment.getRefundedAmount()
                .compareTo(BigDecimal.ZERO) > 0) {

            createException(
                    payment, order, reconciliationRunId,
                    "REFUND_MISMATCH",
                    order.getTotalAmount(), payment.getRefundedAmount(),
                    "Payment has a refund. It requires refund reconciliation."
            );

            return "REFUND_MISMATCH";
        }

        // Existing allocation: ensure its journal entry also exists.
        if (allocationRepository.existsByPaymentIdAndOrderId(
                payment.getId(), order.getId())) {

            journalPostingService.postCapturedPayment(payment);

            return null;
        }

        // Do not allocate a payment already linked to another order.
        if (!allocationRepository.findByPaymentId(payment.getId()).isEmpty()) {

            createException(
                    payment, order, reconciliationRunId,
                    "DUPLICATE_PAYMENT",
                    order.getTotalAmount(), payment.getAmount(),
                    "Payment already has an allocation."
            );

            return "DUPLICATE_PAYMENT";
        }

        BigDecimal paymentAmount = payment.getAmount();

        BigDecimal allocatedAmount = allocationRepository.getTotalAllocated(
                businessAccountId,
                order.getId()
        );

        if (allocatedAmount == null) {
            allocatedAmount = BigDecimal.ZERO;
        }

        BigDecimal remainingAmount =
                order.getTotalAmount().subtract(allocatedAmount);

        // Do not silently discard overpayments.
        if (paymentAmount.compareTo(remainingAmount) > 0) {

            createException(
                    payment, order, reconciliationRunId,
                    "AMOUNT_MISMATCH",
                    remainingAmount, paymentAmount,
                    "Payment exceeds the remaining order balance."
            );

            return "AMOUNT_MISMATCH";
        }

        if (paymentAmount.compareTo(BigDecimal.ZERO) <= 0) {

            createException(
                    payment, order, reconciliationRunId,
                    "AMOUNT_MISMATCH",
                    remainingAmount, paymentAmount,
                    "Payment amount must be greater than zero."
            );

            return "AMOUNT_MISMATCH";
        }

        // Create payment allocation.
        PaymentAllocation allocation = new PaymentAllocation();

        allocation.setBusinessAccountId(businessAccountId);
        allocation.setPaymentId(payment.getId());
        allocation.setOrderId(order.getId());
        allocation.setAllocatedAmount(paymentAmount);

        allocationRepository.save(allocation);

        // Update order payment status.
        BigDecimal newAllocatedAmount =
                allocatedAmount.add(paymentAmount);

        if (newAllocatedAmount.compareTo(order.getTotalAmount()) == 0) {
            order.setStatus("PAID");
        } else {
            order.setStatus("PARTIALLY_PAID");
        }

        orderRepository.save(order);

        // Journal posting joins this payment transaction.
        journalPostingService.postCapturedPayment(payment);

        return null;
    }

    private void createException(
            Payment payment,
            CustomerOrder order,
            UUID reconciliationRunId,
            String exceptionType,
            BigDecimal expectedAmount,
            BigDecimal actualAmount,
            String description) {

        boolean alreadyExists =
                exceptionRepository
                        .existsByBusinessAccountIdAndPaymentIdAndExceptionTypeAndStatusIn(
                                payment.getBusinessAccountId(),
                                payment.getId(),
                                exceptionType,
                                List.of("OPEN", "INVESTIGATING")
                        );

        if (alreadyExists) {
            return;
        }

        ReconciliationException exception =
                new ReconciliationException();

        exception.setBusinessAccountId(payment.getBusinessAccountId());
        exception.setReconciliationRunId(reconciliationRunId);
        exception.setPaymentId(payment.getId());

        if (order != null) {
            exception.setOrderId(order.getId());
        }

        exception.setExceptionType(exceptionType);
        exception.setStatus("OPEN");
        exception.setExpectedAmount(expectedAmount);
        exception.setActualAmount(actualAmount);
        exception.setDescription(description);

        Map<String, Object> details = new HashMap<>();

        details.put("provider", "RAZORPAY");
        details.put("razorpayOrderId", payment.getRazorpayOrderId());

        exception.setDetails(details);

        exceptionRepository.save(exception);
    }
}
