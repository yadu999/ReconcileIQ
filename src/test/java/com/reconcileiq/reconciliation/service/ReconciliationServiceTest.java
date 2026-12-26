
package com.reconcileiq.reconciliation.service;

import com.reconcileiq.payment.entity.Payment;
import com.reconcileiq.payment.repository.PaymentRepository;
import com.reconcileiq.reconciliation.entity.ReconciliationRun;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReconciliationServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private ReconciliationRunService runService;

    @Mock
    private ReconciliationPaymentService paymentService;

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
        when(run.getId()).thenReturn(runId);

        when(runService.createRun(businessAccountId))
                .thenReturn(run);

        when(paymentRepository.findByBusinessAccountIdAndStatus(
                businessAccountId, "CAPTURED"))
                .thenReturn(List.of(payment));
    }

    @Test
    void shouldCompleteRunWhenPaymentIsMatched() {

        when(paymentService.processPayment(
                businessAccountId, paymentId, runId))
                .thenReturn(null);

        when(runService.completeRun(
                eq(businessAccountId),
                eq(runId),
                eq(1),
                eq(1),
                eq(0),
                anyMap()
        )).thenReturn(run);

        ReconciliationRun result =
                reconciliationService.reconcileRazorpay(businessAccountId);

        assertSame(run, result);

        verify(runService).createRun(businessAccountId);

        verify(paymentService).processPayment(
                businessAccountId, paymentId, runId
        );

        verify(runService).completeRun(
                eq(businessAccountId),
                eq(runId),
                eq(1),
                eq(1),
                eq(0),
                anyMap()
        );

        verify(runService, never()).failRun(
                any(), any(), anyInt(), anyInt(), anyInt(), anyString()
        );
    }

    @Test
    void shouldCountUnmatchedPayments() {

        when(paymentService.processPayment(
                businessAccountId, paymentId, runId))
                .thenReturn("UNMATCHED_PAYMENT");

        when(runService.completeRun(
                eq(businessAccountId),
                eq(runId),
                eq(1),
                eq(0),
                eq(1),
                anyMap()
        )).thenReturn(run);

        ReconciliationRun result =
                reconciliationService.reconcileRazorpay(businessAccountId);

        assertSame(run, result);

        verify(runService).completeRun(
                eq(businessAccountId),
                eq(runId),
                eq(1),
                eq(0),
                eq(1),
                argThat(counts ->
                        counts.get("UNMATCHED_PAYMENT") == 1)
        );
    }

    @Test
    void shouldMarkRunFailedWhenPaymentProcessingThrows() {

        when(paymentService.processPayment(
                businessAccountId, paymentId, runId))
                .thenThrow(new IllegalStateException("Test processing failure"));

        doNothing().when(runService).failRun(
                businessAccountId,
                runId,
                1,
                0,
                0,
                "Test processing failure"
        );

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> reconciliationService.reconcileRazorpay(
                        businessAccountId
                )
        );

        assertEquals(
                "Test processing failure",
                exception.getMessage()
        );

        verify(runService).failRun(
                businessAccountId,
                runId,
                1,
                0,
                0,
                "Test processing failure"
        );

        verify(runService, never()).completeRun(
                any(), any(), anyInt(), anyInt(), anyInt(), anyMap()
        );
    }
}
