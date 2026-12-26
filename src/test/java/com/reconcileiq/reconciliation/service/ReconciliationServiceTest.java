
package com.reconcileiq.reconciliation.service;

import com.reconcileiq.ledger.service.JournalPostingService;
import com.reconcileiq.payment.entity.Payment;
import com.reconcileiq.payment.repository.PaymentAllocationRepository;
import com.reconcileiq.payment.repository.PaymentRepository;
import com.reconcileiq.order.repository.CustomerOrderRepository;
import com.reconcileiq.reconciliation.entity.ReconciliationException;
import com.reconcileiq.reconciliation.entity.ReconciliationRun;
import com.reconcileiq.reconciliation.repository.ReconciliationExceptionRepository;
import com.reconcileiq.reconciliation.repository.ReconciliationRunRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReconciliationServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private CustomerOrderRepository orderRepository;

    @Mock
    private PaymentAllocationRepository allocationRepository;

    @Mock
    private ReconciliationRunRepository runRepository;

    @Mock
    private ReconciliationExceptionRepository exceptionRepository;

    @Mock
    private JournalPostingService journalPostingService;

    @InjectMocks
    private ReconciliationService reconciliationService;

    private UUID businessAccountId;
    private UUID paymentId;
    private UUID runId;

    private Payment payment;
    private ReconciliationRun run;

    @BeforeEach
    void setUp() {

        businessAccountId = UUID.randomUUID();
        paymentId = UUID.randomUUID();
        runId = UUID.randomUUID();

        payment = mock(Payment.class);
        run = mock(ReconciliationRun.class);

        when(payment.getId()).thenReturn(paymentId);
        when(payment.getBusinessAccountId()).thenReturn(businessAccountId);
        when(payment.getRazorpayOrderId()).thenReturn(null);
        when(payment.getAmount()).thenReturn(new BigDecimal("500.00"));

        when(run.getId()).thenReturn(runId);

        when(runRepository.saveAndFlush(any(ReconciliationRun.class)))
                .thenReturn(run);

        when(runRepository.save(any(ReconciliationRun.class)))
                .thenReturn(run);

        when(paymentRepository.findByBusinessAccountIdAndStatus(
                businessAccountId, "CAPTURED"))
                .thenReturn(List.of(payment));

        // Return the payment after acquiring its pessimistic lock.
        when(paymentRepository.findForUpdate(businessAccountId, paymentId))
                .thenReturn(Optional.of(payment));
    }

    @Test
    void shouldNotCreateDuplicateWhenActiveExceptionExists() {

        when(exceptionRepository
                .existsByBusinessAccountIdAndPaymentIdAndExceptionTypeAndStatusIn(
                        businessAccountId,
                        paymentId,
                        "UNMATCHED_PAYMENT",
                        List.of("OPEN", "INVESTIGATING")
                ))
                .thenReturn(true);

        ReconciliationRun result =
                reconciliationService.reconcileRazorpay(businessAccountId);

        assertSame(run, result);

        // Verify that the payment lock was acquired.
        verify(paymentRepository, times(1))
                .findForUpdate(businessAccountId, paymentId);

        verify(exceptionRepository, times(1))
                .existsByBusinessAccountIdAndPaymentIdAndExceptionTypeAndStatusIn(
                        businessAccountId,
                        paymentId,
                        "UNMATCHED_PAYMENT",
                        List.of("OPEN", "INVESTIGATING")
                );

        verify(exceptionRepository, never())
                .save(any(ReconciliationException.class));
    }

    @Test
    void shouldCreateExceptionWhenNoActiveExceptionExists() {

        when(exceptionRepository
                .existsByBusinessAccountIdAndPaymentIdAndExceptionTypeAndStatusIn(
                        businessAccountId,
                        paymentId,
                        "UNMATCHED_PAYMENT",
                        List.of("OPEN", "INVESTIGATING")
                ))
                .thenReturn(false);

        ReconciliationRun result =
                reconciliationService.reconcileRazorpay(businessAccountId);

        assertSame(run, result);

        // Verify that the payment lock was acquired.
        verify(paymentRepository, times(1))
                .findForUpdate(businessAccountId, paymentId);

        verify(exceptionRepository, times(1))
                .save(any(ReconciliationException.class));
    }
}
