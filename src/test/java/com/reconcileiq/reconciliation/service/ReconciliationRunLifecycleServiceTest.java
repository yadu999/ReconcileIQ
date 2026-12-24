
package com.reconcileiq.reconciliation.service;

import com.reconcileiq.reconciliation.entity.ReconciliationRun;
import com.reconcileiq.reconciliation.repository.ReconciliationRunRepository;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReconciliationRunLifecycleServiceTest {

    private ReconciliationRunRepository runRepository;
    private SimpleMeterRegistry meterRegistry;
    private ReconciliationRunLifecycleService lifecycleService;

    private UUID businessAccountId;
    private UUID runId;
    private ReconciliationRun run;

    @BeforeEach
    void setUp() {
        runRepository = mock(ReconciliationRunRepository.class);
        meterRegistry = new SimpleMeterRegistry();

        ReconciliationMetricsService metricsService =
                new ReconciliationMetricsService(meterRegistry);

        lifecycleService = new ReconciliationRunLifecycleService(
                runRepository,
                metricsService
        );

        businessAccountId = UUID.randomUUID();
        runId = UUID.randomUUID();

        run = new ReconciliationRun();
        run.setBusinessAccountId(businessAccountId);
        run.setRunType("RAZORPAY");
        run.setStatus("RUNNING");
        run.setStartedAt(
                OffsetDateTime.now(ZoneOffset.UTC).minusSeconds(10)
        );
        run.setTotalRecords(100);

        when(runRepository.findForUpdate(businessAccountId, runId))
                .thenReturn(Optional.of(run));

        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void tearDown() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }

        meterRegistry.close();
    }

    @Test
    void shouldRecordMetricsAfterSuccessfulCompletionCommit() {

        when(runRepository.save(run)).thenReturn(run);

        lifecycleService.completeImport(businessAccountId, runId);

        assertEquals("COMPLETED", run.getStatus());

        // Metrics must not be published before transaction commit.
        assertEquals(
                0.0,
                meterRegistry.counter(
                        "reconcileiq.reconciliation.runs",
                        "status", "COMPLETED"
                ).count()
        );

        runAfterCommitCallbacks();

        assertEquals(
                1.0,
                meterRegistry.counter(
                        "reconcileiq.reconciliation.runs",
                        "status", "COMPLETED"
                ).count()
        );

        assertEquals(
                100.0,
                meterRegistry.counter(
                        "reconcileiq.reconciliation.records",
                        "run_type", "RAZORPAY"
                ).count()
        );

        assertEquals(
                1,
                meterRegistry.timer(
                        "reconcileiq.reconciliation.duration",
                        "run_type", "RAZORPAY"
                ).count()
        );
    }

    @Test
    void shouldRecordFailedRunAfterCommit() {

        when(runRepository.save(run)).thenReturn(run);

        lifecycleService.failImport(
                businessAccountId,
                runId,
                new RuntimeException("Test failure")
        );

        assertEquals("FAILED", run.getStatus());

        assertEquals(
                0.0,
                meterRegistry.counter(
                        "reconcileiq.reconciliation.runs",
                        "status", "FAILED"
                ).count()
        );

        runAfterCommitCallbacks();

        assertEquals(
                1.0,
                meterRegistry.counter(
                        "reconcileiq.reconciliation.runs",
                        "status", "FAILED"
                ).count()
        );

        assertEquals(
                0.0,
                meterRegistry.counter(
                        "reconcileiq.reconciliation.runs",
                        "status", "COMPLETED"
                ).count()
        );
    }

    @Test
    void shouldNotRecordMetricsWhenTransactionRollsBack() {

        when(runRepository.save(run)).thenReturn(run);

        lifecycleService.completeImport(businessAccountId, runId);

        // Simulate rollback: do not execute afterCommit callbacks.

        assertEquals(
                0.0,
                meterRegistry.counter(
                        "reconcileiq.reconciliation.runs",
                        "status", "COMPLETED"
                ).count()
        );

        assertEquals(
                0,
                meterRegistry.timer(
                        "reconcileiq.reconciliation.duration",
                        "run_type", "RAZORPAY"
                ).count()
        );
    }

    @Test
    void shouldNotRecordMetricsForAlreadyFailedRun() {

        run.setStatus("FAILED");

        lifecycleService.failImport(
                businessAccountId,
                runId,
                new RuntimeException("Repeated failure")
        );

        assertEquals(
                0,
                TransactionSynchronizationManager.getSynchronizations().size()
        );

        assertEquals(
                0.0,
                meterRegistry.counter(
                        "reconcileiq.reconciliation.runs",
                        "status", "FAILED"
                ).count()
        );

        verify(runRepository, never()).save(run);
    }

    @Test
    void shouldRejectCompletingAnAlreadyFailedRun() {

        run.setStatus("FAILED");

        assertThrows(
                IllegalStateException.class,
                () -> lifecycleService.completeImport(
                        businessAccountId,
                        runId
                )
        );

        assertEquals(
                0,
                TransactionSynchronizationManager.getSynchronizations().size()
        );
    }

    private void runAfterCommitCallbacks() {
        List<TransactionSynchronization> synchronizations =
                TransactionSynchronizationManager.getSynchronizations();

        synchronizations.forEach(
                TransactionSynchronization::afterCommit
        );
    }
}
