
package com.reconcileiq.settlement.controller;

import com.reconcileiq.settlement.dto.CreateSettlementRequest;
import com.reconcileiq.settlement.dto.SettlementResponse;
import com.reconcileiq.settlement.service.SettlementService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/settlements")
public class SettlementController {

    private final SettlementService settlementService;

    public SettlementController(SettlementService settlementService) {
        this.settlementService = settlementService;
    }

    @PostMapping("/{businessAccountId}/manual")
    public ResponseEntity<SettlementResponse> createManualSettlement(
            @PathVariable UUID businessAccountId,
            @RequestBody CreateSettlementRequest request) {

        SettlementResponse response =
                settlementService.createManualSettlement(
                        businessAccountId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @PostMapping("/{businessAccountId}/{settlementId}/post")
    public ResponseEntity<SettlementResponse> postSettlement(
            @PathVariable UUID businessAccountId,
            @PathVariable UUID settlementId) {

        SettlementResponse response =
                settlementService.postSettlement(
                        businessAccountId, settlementId);

        return ResponseEntity.ok(response);
    }
}
