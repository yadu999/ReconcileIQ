
package com.reconcileiq.reconciliation.service;

import com.reconcileiq.reconciliation.entity.ReconciliationRun;
import com.reconcileiq.reconciliation.repository.ReconciliationRunRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class ReconciliationRunService {

    private final ReconciliationRunRepository runRepository;

    public ReconciliationRunService(
            ReconciliationRunRepository runRepository) {
        this.runRepository = runRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ReconciliationRun createRun(UUID businessAccountId) {

        ReconciliationRun run = new ReconciliationRun();

        OffsetDateTime now = OffsetDateTime.now();

        run.setBusinessAccountId(businessAccountId);
        run.setRunType("RAZORPAY");
        run.setStatus("RUNNING");
        run.setStartedAt(now);
        run.setLastHeartbeatAt(now);

        return runRepository.saveAndFlush(run);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void initializeProgress(
            UUID businessAccountId,
            UUID runId,
            int total) {

        runRepository.initializeProgress(
                businessAccountId,
                runId,
                total
        );
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordProcessedPayment(
            UUID businessAccountId,
            UUID runId,
            boolean matched) {

        int matchedIncrement = matched ? 1 : 0;
        int unmatchedIncrement = matched ? 0 : 1;

        runRepository.recordProcessedPayment(
                businessAccountId,
                runId,
                matchedIncrement,
                unmatchedIncrement
        );
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void heartbeat(UUID businessAccountId, UUID runId) {

        runRepository.updateHeartbeat(businessAccountId, runId);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ReconciliationRun completeRun(
            UUID businessAccountId,
            UUID runId,
            int total,
            int matched,
            int unmatched,
            Map<String, Integer> exceptionCounts) {

        ReconciliationRun run = getRun(businessAccountId, runId);

        run.setTotalRecords(total);
        run.setMatchedRecords(matched);
        run.setUnmatchedRecords(unmatched);
        run.setStatus("COMPLETED");
        run.setCompletedAt(OffsetDateTime.now());

        Map<String, Object> summary = new HashMap<>();
        summary.put("provider", "RAZORPAY");
        summary.put("matched", matched);
        summary.put("unmatched", unmatched);
        summary.put("exceptions", exceptionCounts);

        run.setSummary(summary);

        return runRepository.saveAndFlush(run);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void failRun(
            UUID businessAccountId,
            UUID runId,
            int total,
            int matched,
            int unmatched,
            String errorMessage) {

        ReconciliationRun run = getRun(businessAccountId, runId);

        run.setTotalRecords(total);
        run.setMatchedRecords(matched);
        run.setUnmatchedRecords(unmatched);
        run.setStatus("FAILED");
        run.setCompletedAt(OffsetDateTime.now());

        Map<String, Object> summary = new HashMap<>();
        summary.put("provider", "RAZORPAY");
        summary.put("error", errorMessage);

        run.setSummary(summary);

        runRepository.saveAndFlush(run);
    }

    private ReconciliationRun getRun(
            UUID businessAccountId,
            UUID runId) {

        return runRepository
                .findByBusinessAccountIdAndId(businessAccountId, runId)
                .orElseThrow(() -> new IllegalStateException(
                        "Reconciliation run not found: " + runId
                ));
    }
}
