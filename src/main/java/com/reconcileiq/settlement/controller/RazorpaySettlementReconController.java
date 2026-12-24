
package com.reconcileiq.settlement.controller;

import com.reconcileiq.account.service.BusinessAccountValidator;
import com.reconcileiq.reconciliation.entity.ReconciliationRun;
import com.reconcileiq.settlement.dto.RazorpaySettlementReconRecordResponse;
import com.reconcileiq.settlement.service.RazorpaySettlementReconIngestionService;
import com.reconcileiq.settlement.service.RazorpaySettlementReconRecordQueryService;

import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.DateTimeException;
import java.time.YearMonth;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reconciliation/razorpay")
public class RazorpaySettlementReconController {

    private final RazorpaySettlementReconIngestionService ingestionService;
    private final RazorpaySettlementReconRecordQueryService queryService;
    private final BusinessAccountValidator businessAccountValidator;

    public RazorpaySettlementReconController(
            RazorpaySettlementReconIngestionService ingestionService,
            RazorpaySettlementReconRecordQueryService queryService,
            BusinessAccountValidator businessAccountValidator) {

        this.ingestionService = ingestionService;
        this.queryService = queryService;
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

    @GetMapping("/{businessAccountId}/records")
    public ResponseEntity<Page<RazorpaySettlementReconRecordResponse>>
    getSettlementReconRecords(
            @PathVariable UUID businessAccountId,
            @RequestParam(required = false) String paymentId,
            @RequestParam(required = false) String settlementId,
            @RequestParam(required = false) String entityType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        Page<RazorpaySettlementReconRecordResponse> records =
                queryService.searchRecords(
                        businessAccountId,
                        paymentId,
                        settlementId,
                        entityType,
                        page,
                        size);

        return ResponseEntity.ok(records);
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
