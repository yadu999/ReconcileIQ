
package com.reconcileiq.settlement.controller;

import com.reconcileiq.settlement.client.RazorpayClient;
import com.reconcileiq.settlement.dto.RazorpaySettlementCollectionResponse;
import com.reconcileiq.settlement.dto.RazorpaySettlementReconCollectionResponse;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/dev/razorpay")
public class RazorpayTestController {

    private final RazorpayClient razorpayClient;

    public RazorpayTestController(RazorpayClient razorpayClient) {
        this.razorpayClient = razorpayClient;
    }

    @GetMapping(
            value = "/settlements",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<RazorpaySettlementCollectionResponse>
    fetchSettlements(
            @RequestParam(defaultValue = "10") int count,
            @RequestParam(defaultValue = "0") int skip
    ) {

        RazorpaySettlementCollectionResponse response =
                razorpayClient.fetchSettlements(count, skip);

        return ResponseEntity.ok(response);
    }

    @GetMapping(
            value = "/settlement-recon",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<RazorpaySettlementReconCollectionResponse>
    fetchSettlementRecon(
            @RequestParam int year,
            @RequestParam int month,
            @RequestParam(required = false) Integer day,
            @RequestParam(defaultValue = "100") int count,
            @RequestParam(defaultValue = "0") int skip
    ) {

        RazorpaySettlementReconCollectionResponse response =
                razorpayClient.fetchSettlementRecon(
                        year,
                        month,
                        day,
                        count,
                        skip
                );

        return ResponseEntity.ok(response);
    }
}
