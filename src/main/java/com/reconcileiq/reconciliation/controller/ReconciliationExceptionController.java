
package com.reconcileiq.reconciliation.controller;

import com.reconcileiq.reconciliation.entity.ReconciliationException;
import com.reconcileiq.reconciliation.service.ReconciliationExceptionService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reconciliation/exceptions")
public class ReconciliationExceptionController {

    private final ReconciliationExceptionService exceptionService;

    public ReconciliationExceptionController(
            ReconciliationExceptionService exceptionService) {
        this.exceptionService = exceptionService;
    }

    // List all exceptions or filter by status.
    @GetMapping("/{businessAccountId}")
    public List<ReconciliationException> getExceptions(
            @PathVariable UUID businessAccountId,
            @RequestParam(required = false) String status) {

        return exceptionService.getExceptions(
                businessAccountId,
                status);
    }

    // Get details of an individual exception.
    @GetMapping("/{businessAccountId}/{exceptionId}")
    public ReconciliationException getException(
            @PathVariable UUID businessAccountId,
            @PathVariable UUID exceptionId) {

        return exceptionService.getException(
                businessAccountId,
                exceptionId);
    }

    // Update an exception's status.
    @PatchMapping("/{businessAccountId}/{exceptionId}/status")
    public ReconciliationException updateStatus(
            @PathVariable UUID businessAccountId,
            @PathVariable UUID exceptionId,
            @RequestBody Map<String, String> request) {

        return exceptionService.updateStatus(
                businessAccountId,
                exceptionId,
                request.get("status"));
    }
}

