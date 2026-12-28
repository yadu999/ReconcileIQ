
package com.reconcileiq.reconciliation.controller;

import com.reconcileiq.reconciliation.dto.ReconciliationRunDetailResponse;
import com.reconcileiq.reconciliation.dto.ReconciliationRunProgressResponse;
import com.reconcileiq.reconciliation.dto.ReconciliationRunSummaryResponse;
import com.reconcileiq.reconciliation.entity.ReconciliationRun;
import com.reconcileiq.reconciliation.repository.ReconciliationRunRepository;
import com.reconcileiq.reconciliation.service.ReconciliationMonitoringService;
import com.reconcileiq.reconciliation.service.ReconciliationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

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

    // Get paginated reconciliation history with optional run-type filtering
@GetMapping("/runs/{businessAccountId}/page")
public ResponseEntity<Page<ReconciliationRun>> getPaginatedRuns(
        @PathVariable UUID businessAccountId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(required = false) String runType) {

    if (page < 0) {
        throw new IllegalArgumentException("Page cannot be negative");
    }

    if (size < 1 || size > 100) {
        throw new IllegalArgumentException(
                "Page size must be between 1 and 100"
        );
    }

    Pageable pageable = PageRequest.of(
            page,
            size,
            Sort.by(Sort.Direction.DESC, "createdAt")
    );

    Page<ReconciliationRun> runs;

    if (runType == null || runType.isBlank()) {
        runs = runRepository.findByBusinessAccountId(
                businessAccountId,
                pageable
        );
    } else {
        runs = runRepository.findByBusinessAccountIdAndRunType(
                businessAccountId,
                runType.trim().toUpperCase(),
                pageable
        );
    }

    return ResponseEntity.ok(runs);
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

    // Get aggregate reconciliation statistics, optionally filtered by run type
@GetMapping("/runs/{businessAccountId}/summary")
public ResponseEntity<ReconciliationRunSummaryResponse> getRunSummary(
        @PathVariable UUID businessAccountId,
        @RequestParam(required = false) String runType) {

    return ResponseEntity.ok(
            monitoringService.getRunSummary(
                    businessAccountId,
                    runType
            )
    );
}
}
