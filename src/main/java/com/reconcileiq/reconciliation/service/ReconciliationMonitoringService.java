
package com.reconcileiq.reconciliation.service;

import com.reconcileiq.reconciliation.dto.ReconciliationRunDetailResponse;
import com.reconcileiq.reconciliation.dto.ReconciliationRunProgressResponse;
import com.reconcileiq.reconciliation.dto.ReconciliationRunSummaryResponse;
import com.reconcileiq.reconciliation.entity.ReconciliationRun;
import com.reconcileiq.reconciliation.repository.ReconciliationRunRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class ReconciliationMonitoringService {

    private final ReconciliationRunRepository runRepository;

    @Value("${reconciliation.stale-run-recovery.timeout-minutes:30}")
    private long heartbeatTimeoutMinutes;

    public ReconciliationMonitoringService(
            ReconciliationRunRepository runRepository) {
        this.runRepository = runRepository;
    }

    public ReconciliationRunDetailResponse getRunDetails(
            UUID businessAccountId,
            UUID runId) {

        ReconciliationRun run = runRepository
                .findByBusinessAccountIdAndId(businessAccountId, runId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Reconciliation run not found"
                ));

        ReconciliationRunDetailResponse response =
                new ReconciliationRunDetailResponse();

        response.setId(run.getId());
        response.setBusinessAccountId(run.getBusinessAccountId());
        response.setRunType(run.getRunType());
        response.setStatus(run.getStatus());
        response.setStartedAt(run.getStartedAt());
        response.setLastHeartbeatAt(run.getLastHeartbeatAt());
        response.setCompletedAt(run.getCompletedAt());
        response.setCreatedAt(run.getCreatedAt());
        response.setTotalRecords(run.getTotalRecords());
        response.setMatchedRecords(run.getMatchedRecords());
        response.setUnmatchedRecords(run.getUnmatchedRecords());
        response.setSummary(run.getSummary());

        return response;
    }

    public ReconciliationRunProgressResponse getRunProgress(
            UUID businessAccountId,
            UUID runId) {

        ReconciliationRun run = runRepository
                .findByBusinessAccountIdAndId(businessAccountId, runId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Reconciliation run not found"
                ));

        int total = valueOrZero(run.getTotalRecords());
        int matched = valueOrZero(run.getMatchedRecords());
        int unmatched = valueOrZero(run.getUnmatchedRecords());

        int processed = matched + unmatched;

        double percentage = total == 0
                ? ("COMPLETED".equals(run.getStatus()) ? 100.0 : 0.0)
                : Math.min(100.0, processed * 100.0 / total);

        boolean heartbeatHealthy =
                !"RUNNING".equals(run.getStatus())
                || (run.getLastHeartbeatAt() != null
                && run.getLastHeartbeatAt().isAfter(
                        OffsetDateTime.now().minusMinutes(
                                heartbeatTimeoutMinutes
                        )
                ));

        ReconciliationRunProgressResponse response =
                new ReconciliationRunProgressResponse();

        response.setRunId(run.getId());
        response.setStatus(run.getStatus());
        response.setTotalRecords(total);
        response.setProcessedRecords(processed);
        response.setMatchedRecords(matched);
        response.setUnmatchedRecords(unmatched);
        response.setProgressPercentage(percentage);
        response.setStartedAt(run.getStartedAt());
        response.setLastHeartbeatAt(run.getLastHeartbeatAt());
        response.setHeartbeatHealthy(heartbeatHealthy);

        return response;
    }

    // Existing method: preserves compatibility with current callers.
    public ReconciliationRunSummaryResponse getRunSummary(
            UUID businessAccountId) {
        return getRunSummary(businessAccountId, null);
    }

    // New method: optionally filters summary by run type.
    public ReconciliationRunSummaryResponse getRunSummary(
            UUID businessAccountId,
            String runType) {

        List<ReconciliationRun> runs;

        if (runType == null || runType.isBlank()) {
            runs = runRepository
                    .findByBusinessAccountIdOrderByCreatedAtDesc(
                            businessAccountId
                    );
        } else {
            runs = runRepository
                    .findByBusinessAccountIdAndRunTypeOrderByCreatedAtDesc(
                            businessAccountId,
                            runType.trim().toUpperCase()
                    );
        }

        long totalRuns = runs.size();
        long runningRuns = 0;
        long completedRuns = 0;
        long failedRuns = 0;
        long totalRecords = 0;
        long matchedRecords = 0;
        long unmatchedRecords = 0;

        for (ReconciliationRun run : runs) {

            if ("RUNNING".equals(run.getStatus())) {
                runningRuns++;
            } else if ("COMPLETED".equals(run.getStatus())) {
                completedRuns++;
            } else if ("FAILED".equals(run.getStatus())) {
                failedRuns++;
            }

            totalRecords += valueOrZero(run.getTotalRecords());
            matchedRecords += valueOrZero(run.getMatchedRecords());
            unmatchedRecords += valueOrZero(run.getUnmatchedRecords());
        }

        ReconciliationRunSummaryResponse response =
                new ReconciliationRunSummaryResponse();

        response.setTotalRuns(totalRuns);
        response.setRunningRuns(runningRuns);
        response.setCompletedRuns(completedRuns);
        response.setFailedRuns(failedRuns);
        response.setTotalRecords(totalRecords);
        response.setMatchedRecords(matchedRecords);
        response.setUnmatchedRecords(unmatchedRecords);

        return response;
    }

    private int valueOrZero(Integer value) {
        return value == null ? 0 : value;
    }
}
