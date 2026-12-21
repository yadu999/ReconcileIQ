
package com.reconcileiq.webhook.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.reconcileiq.webhook.entity.RazorpayWebhookEvent;
import com.reconcileiq.webhook.repository.RazorpayWebhookEventRepository;
import com.reconcileiq.webhook.service.RazorpaySignatureService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/webhooks/razorpay")
public class RazorpayWebhookController {

    private final RazorpaySignatureService signatureService;
    private final RazorpayWebhookEventRepository webhookRepository;
    private final ObjectMapper objectMapper;

    public RazorpayWebhookController(
        RazorpaySignatureService signatureService,
        RazorpayWebhookEventRepository webhookRepository) {

    this.signatureService = signatureService;
    this.webhookRepository = webhookRepository;
    this.objectMapper = new ObjectMapper();
}

    @PostMapping("/{businessAccountId}")
    public ResponseEntity<Map<String, Object>> receiveWebhook(
            @PathVariable UUID businessAccountId,
            @RequestHeader(
                value = "X-Razorpay-Signature",
                required = false
            ) String signature,
            @RequestHeader(
                value = "x-razorpay-event-id",
                required = false
            ) String eventId,
            @RequestHeader(
                value = "x-razorpay-event",
                required = false
            ) String eventType,
            @RequestBody String rawPayload) {

        // 1. Validate required headers
        if (signature == null || eventId == null || eventType == null
                || eventId.isBlank() || eventType.isBlank()) {

            return ResponseEntity.badRequest().body(
                Map.of("status", "ERROR",
                       "message", "Missing required webhook headers")
            );
        }

        // 2. Verify Razorpay signature against the original raw body
        if (!signatureService.verifySignature(rawPayload, signature)) {

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                Map.of("status", "ERROR",
                       "message", "Invalid webhook signature")
            );
        }

        // 3. Check whether this event was already received
        if (webhookRepository.existsByBusinessAccountIdAndEventId(
                businessAccountId, eventId)) {

            return ResponseEntity.ok(
                Map.of("status", "OK",
                       "message", "Duplicate event ignored")
            );
        }

        // 4. Parse the verified JSON payload
        Map<String, Object> payload;

        try {
            payload = objectMapper.readValue(
                rawPayload,
                new TypeReference<Map<String, Object>>() {}
            );
        } catch (Exception exception) {

            return ResponseEntity.badRequest().body(
                Map.of("status", "ERROR",
                       "message", "Invalid JSON payload")
            );
        }

        // 5. Create webhook event record
        RazorpayWebhookEvent webhookEvent =
                new RazorpayWebhookEvent();

        webhookEvent.setBusinessAccountId(businessAccountId);
        webhookEvent.setEventId(eventId);
        webhookEvent.setEventType(eventType);
        webhookEvent.setSignatureVerified(true);
        webhookEvent.setProcessingStatus("RECEIVED");
        webhookEvent.setPayload(new HashMap<>(payload));

        // 6. Save event in PostgreSQL
        webhookRepository.save(webhookEvent);

        return ResponseEntity.ok(
            Map.of(
                "status", "OK",
                "message", "Webhook received successfully",
                "eventId", eventId
            )
        );
    }
}
