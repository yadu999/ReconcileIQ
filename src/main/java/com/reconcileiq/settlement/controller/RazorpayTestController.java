
package com.reconcileiq.settlement.controller;

import com.reconcileiq.settlement.client.RazorpayClient;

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
    public ResponseEntity<String> fetchSettlements(
            @RequestParam(defaultValue = "10") int count,
            @RequestParam(defaultValue = "0") int skip) {

        String response =
                razorpayClient.fetchSettlements(count, skip);

        return ResponseEntity.ok(response);
    }
}
