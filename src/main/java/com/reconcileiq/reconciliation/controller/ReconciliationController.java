
package com.reconcileiq.reconciliation.controller;

import com.reconcileiq.reconciliation.dto.ReconciliationRunDetailResponse;
import com.reconcileiq.reconciliation.dto.ReconciliationRunProgressResponse;
import com.reconcileiq.reconciliation.dto.ReconciliationRunSummaryResponse;
import com.reconcileiq.reconciliation.entity.ReconciliationRun;
import com.reconcileiq.reconciliation.repository.ReconciliationRunRepository;
import com.reconcileiq.reconciliation.service.ReconciliationMonitoringService;
import com.reconcileiq.reconciliation.service.ReconciliationService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reconciliation")
public class ReconciliationController {

    private final ReconciliationService reconciliationService;
    private final ReconciliationRunRepository runRepository;
    private final ReconciliationMonitoringService monitoringService;

    public ReconciliationController(
            ReconciliationService reconciliationService,
            ReconciliationRunRepository runRepository,
            ReconciliationMonitoringService monitoringService) {

        this.reconciliationService = reconciliationService;
        this.runRepository = runRepository;
        this.monitoringService = monitoringService;
    }

    // Start Razorpay reconciliation
    @PostMapping("/razorpay/{businessAccountId}/run")
    public ResponseEntity<ReconciliationRun> runRazorpayReconciliation(
            @PathVariable UUID businessAccountId) {

        ReconciliationRun run =
                reconciliationService.reconcileRazorpay(businessAccountId);

        return ResponseEntity.ok(run);
    }

    // Get reconciliation run history
    @GetMapping("/runs/{businessAccountId}")
    public ResponseEntity<List<ReconciliationRun>> getRuns(
            @PathVariable UUID businessAccountId) {

        return ResponseEntity.ok(
                runRepository.findByBusinessAccountIdOrderByCreatedAtDesc(
                        businessAccountId
                )
        );
    }

    // Get detailed information about one run
    @GetMapping("/runs/{businessAccountId}/{runId}")
    public ResponseEntity<ReconciliationRunDetailResponse> getRunDetails(
            @PathVariable UUID businessAccountId,
            @PathVariable UUID runId) {

        return ResponseEntity.ok(
                monitoringService.getRunDetails(
                        businessAccountId,
                        runId
                )
        );
    }

    // Get live progress of a run
    @GetMapping("/runs/{businessAccountId}/{runId}/progress")
    public ResponseEntity<ReconciliationRunProgressResponse> getRunProgress(
            @PathVariable UUID businessAccountId,
            @PathVariable UUID runId) {

        return ResponseEntity.ok(
                monitoringService.getRunProgress(
                        businessAccountId,
                        runId
                )
        );
    }

    // Get aggregate reconciliation statistics
    @GetMapping("/runs/{businessAccountId}/summary")
    public ResponseEntity<ReconciliationRunSummaryResponse> getRunSummary(
            @PathVariable UUID businessAccountId) {

        return ResponseEntity.ok(
                monitoringService.getRunSummary(businessAccountId)
        );
    }
}
