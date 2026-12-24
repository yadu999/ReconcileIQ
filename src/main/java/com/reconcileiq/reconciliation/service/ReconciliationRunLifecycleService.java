
package com.reconcileiq.reconciliation.service;

import com.reconcileiq.reconciliation.entity.ReconciliationRun;
import com.reconcileiq.reconciliation.repository.ReconciliationRunRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class ReconciliationRunLifecycleService {

    private final ReconciliationRunRepository runRepository;
    private final ReconciliationMetricsService metricsService;

    public ReconciliationRunLifecycleService(
            ReconciliationRunRepository runRepository,
            ReconciliationMetricsService metricsService) {
        this.runRepository = runRepository;
        this.metricsService = metricsService;
    }

    @Transactional
    public ReconciliationRun startSettlementReconImport(
            UUID businessAccountId,
            int year,
            int month,
            Integer day) {

        if (businessAccountId == null) {
            throw new IllegalArgumentException(
                    "Business account ID is required");
        }

        ReconciliationRun run = new ReconciliationRun();
        run.setBusinessAccountId(businessAccountId);
        run.setRunType("RAZORPAY");
        run.setStatus("RUNNING");
        run.setStartedAt(OffsetDateTime.now(ZoneOffset.UTC));
        run.setTotalRecords(0);
        run.setMatchedRecords(0);
        run.setUnmatchedRecords(0);

        Map<String, Object> summary = new HashMap<>();
        summary.put("operation", "SETTLEMENT_RECON_IMPORT");
        summary.put("provider", "RAZORPAY");
        summary.put("year", year);
        summary.put("month", month);
        summary.put("day", day);
        summary.put("recordsFetched", 0);
        summary.put("pagesFetched", 0);

        run.setSummary(summary);

        return runRepository.saveAndFlush(run);
    }

    @Transactional
    public ReconciliationRun completeImport(
            UUID businessAccountId,
            UUID runId) {

        ReconciliationRun run = getRunningRun(businessAccountId, runId);

        run.setStatus("COMPLETED");
        run.setCompletedAt(OffsetDateTime.now(ZoneOffset.UTC));

        run.getSummary().put("result", "SUCCESS");

        ReconciliationRun savedRun = runRepository.save(run);

        String runType = run.getRunType();
        OffsetDateTime startedAt = run.getStartedAt();
        OffsetDateTime completedAt = run.getCompletedAt();
        int totalRecords = run.getTotalRecords() == null
                ? 0 : run.getTotalRecords();

        afterCommit(() -> metricsService.recordCompleted(
                runType,
                startedAt,
                completedAt,
                totalRecords
        ));

        return savedRun;
    }

    @Transactional
    public void failImport(
            UUID businessAccountId,
            UUID runId,
            Exception exception) {

        ReconciliationRun run = runRepository
                .findForUpdate(businessAccountId, runId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Reconciliation run not found"));

        if (!"RUNNING".equals(run.getStatus())) {
            return;
        }

        run.setStatus("FAILED");
        run.setCompletedAt(OffsetDateTime.now(ZoneOffset.UTC));

        Map<String, Object> summary = run.getSummary();

        if (summary == null) {
            summary = new HashMap<>();
            run.setSummary(summary);
        }

        summary.put("result", "FAILED");
        summary.put("errorType", exception.getClass().getSimpleName());
        summary.put("errorMessage", safeMessage(exception));

        runRepository.save(run);

        String runType = run.getRunType();

        afterCommit(() -> metricsService.recordFailed(runType));
    }

    private void afterCommit(Runnable action) {

        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            throw new IllegalStateException(
                    "Transaction synchronization is not active");
        }

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        action.run();
                    }
                }
        );
    }

    private ReconciliationRun getRunningRun(
            UUID businessAccountId,
            UUID runId) {

        ReconciliationRun run = runRepository
                .findForUpdate(businessAccountId, runId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Reconciliation run not found"));

        if (!"RUNNING".equals(run.getStatus())) {
            throw new IllegalStateException(
                    "Reconciliation run is not RUNNING");
        }

        return run;
    }

    private String safeMessage(Exception exception) {
        String message = exception.getMessage();

        if (message == null || message.isBlank()) {
            return "Import failed. Check application logs for details.";
        }

        return message.length() > 500
                ? message.substring(0, 500)
                : message;
    }
}
