
package com.reconcileiq.reconciliation.controller;

import com.reconcileiq.reconciliation.dto.ReconciliationDashboardResponse;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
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

    // Get complete reconciliation run history
    @GetMapping("/runs/{businessAccountId}")
    public ResponseEntity<List<ReconciliationRun>> getRuns(
            @PathVariable UUID businessAccountId) {

        return ResponseEntity.ok(
                runRepository.findByBusinessAccountIdOrderByCreatedAtDesc(
                        businessAccountId
                )
        );
    }

    // Get paginated reconciliation history with optional filters
    @GetMapping("/runs/{businessAccountId}/page")
    public ResponseEntity<Page<ReconciliationRun>> getPaginatedRuns(
            @PathVariable UUID businessAccountId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String runType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {

        if (page < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page cannot be negative"
            );
        }

        if (size < 1 || size > 100) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page size must be between 1 and 100"
            );
        }

        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Start date cannot be after end date"
            );
        }

        OffsetDateTime fromDate = from == null
                ? null
                : from.atStartOfDay().atOffset(ZoneOffset.UTC);

        OffsetDateTime toDate = to == null
                ? null
                : to.plusDays(1)
                        .atStartOfDay()
                        .atOffset(ZoneOffset.UTC);

        String normalizedRunType =
                normalizeRunType(runType);

        String normalizedStatus =
                status == null || status.isBlank()
                        ? null
                        : status.trim().toUpperCase(Locale.ROOT);

        if (normalizedStatus != null
                && !List.of("PENDING", "RUNNING", "COMPLETED", "FAILED")
                        .contains(normalizedStatus)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid status. Allowed values: PENDING, RUNNING, COMPLETED, FAILED"
            );
        }

        Pageable pageable = PageRequest.of(page, size);

        Page<ReconciliationRun> runs =
                runRepository.findFilteredRuns(
                        businessAccountId,
                        normalizedRunType,
                        normalizedStatus,
                        fromDate,
                        toDate,
                        pageable
                );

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

    // Get aggregate reconciliation statistics with optional run-type filtering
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

    // Get reconciliation operations dashboard
    @GetMapping("/dashboard/{businessAccountId}")
    public ResponseEntity<ReconciliationDashboardResponse> getDashboard(
            @PathVariable UUID businessAccountId,
            @RequestParam(required = false) String runType,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {

        if (from != null && to != null && from.isAfter(to)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Start date cannot be after end date"
            );
        }

        OffsetDateTime fromDate = from == null
                ? null
                : from.atStartOfDay().atOffset(ZoneOffset.UTC);

        OffsetDateTime toDate = to == null
                ? null
                : to.plusDays(1)
                        .atStartOfDay()
                        .atOffset(ZoneOffset.UTC);

        return ResponseEntity.ok(
                monitoringService.getDashboard(
                        businessAccountId,
                        normalizeRunType(runType),
                        fromDate,
                        toDate
                )
        );
    }

    private String normalizeRunType(String runType) {
        return runType == null || runType.isBlank()
                ? null
                : runType.trim().toUpperCase(Locale.ROOT);
    }
}
