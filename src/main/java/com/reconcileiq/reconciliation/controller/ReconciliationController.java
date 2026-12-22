
package com.reconcileiq.reconciliation.controller;

import com.reconcileiq.reconciliation.entity.ReconciliationRun;
import com.reconcileiq.reconciliation.repository.ReconciliationRunRepository;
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

    public ReconciliationController(
            ReconciliationService reconciliationService,
            ReconciliationRunRepository runRepository) {

        this.reconciliationService = reconciliationService;
        this.runRepository = runRepository;
    }

    @PostMapping("/razorpay/{businessAccountId}/run")
    public ResponseEntity<ReconciliationRun> runRazorpayReconciliation(
            @PathVariable UUID businessAccountId) {

        ReconciliationRun run =
                reconciliationService.reconcileRazorpay(businessAccountId);

        return ResponseEntity.ok(run);
    }

    @GetMapping("/runs/{businessAccountId}")
    public ResponseEntity<List<ReconciliationRun>> getRuns(
            @PathVariable UUID businessAccountId) {

        return ResponseEntity.ok(
                runRepository
                        .findByBusinessAccountIdOrderByCreatedAtDesc(
                                businessAccountId)
        );
    }
}
