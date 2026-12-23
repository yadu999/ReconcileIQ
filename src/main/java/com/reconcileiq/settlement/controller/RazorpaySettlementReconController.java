
package com.reconcileiq.settlement.controller;

import com.reconcileiq.account.service.BusinessAccountValidator;
import com.reconcileiq.reconciliation.entity.ReconciliationRun;
import com.reconcileiq.settlement.service.RazorpaySettlementReconIngestionService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.DateTimeException;
import java.time.YearMonth;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reconciliation/razorpay")
public class RazorpaySettlementReconController {

    private final RazorpaySettlementReconIngestionService ingestionService;
    private final BusinessAccountValidator businessAccountValidator;

    public RazorpaySettlementReconController(
            RazorpaySettlementReconIngestionService ingestionService,
            BusinessAccountValidator businessAccountValidator) {

        this.ingestionService = ingestionService;
        this.businessAccountValidator = businessAccountValidator;
    }

    @PostMapping("/{businessAccountId}/settlement-import")
    public ResponseEntity<ReconciliationRun> importSettlementRecon(
            @PathVariable UUID businessAccountId,
            @RequestParam int year,
            @RequestParam int month,
            @RequestParam(required = false) Integer day) {

        validateDate(year, month, day);

        businessAccountValidator.requireExisting(businessAccountId);

        ReconciliationRun run =
                ingestionService.importSettlementRecon(
                        businessAccountId,
                        year,
                        month,
                        day);

        return ResponseEntity.ok(run);
    }

    private void validateDate(int year, int month, Integer day) {

        if (year < 2000 || year > 9999) {
            throw new IllegalArgumentException(
                    "Year must be between 2000 and 9999");
        }

        try {
            YearMonth requestedMonth = YearMonth.of(year, month);

            if (day != null
                    && (day < 1 || day > requestedMonth.lengthOfMonth())) {
                throw new IllegalArgumentException(
                        "Day is invalid for the requested month and year");
            }

        } catch (DateTimeException exception) {
            throw new IllegalArgumentException(
                    "Invalid year or month",
                    exception);
        }
    }
}
