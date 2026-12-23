
package com.reconcileiq.settlement.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.reconcileiq.settlement.dto.RazorpaySettlementReconItem;
import com.reconcileiq.settlement.entity.RazorpaySettlementReconRecord;

import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Component
public class RazorpaySettlementReconRecordMapper {

    private static final Set<String> SUPPORTED_ENTITY_TYPES =
            Set.of("payment", "refund", "transfer", "adjustment");

    private final ObjectMapper objectMapper;

    public RazorpaySettlementReconRecordMapper(
            ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public RazorpaySettlementReconRecord toRecord(
            RazorpaySettlementReconItem item,
            UUID businessAccountId,
            UUID reconciliationRunId) {

        if (item == null) {
            throw new IllegalArgumentException(
                    "Razorpay reconciliation item cannot be null.");
        }

        if (businessAccountId == null || reconciliationRunId == null) {
            throw new IllegalArgumentException(
                    "Business account and reconciliation run IDs are required.");
        }

        String entityId = requireText(
                item.getEntityId(), "Razorpay entity ID");

        String entityType = requireText(
                item.getType(), "Razorpay entity type")
                .toLowerCase(Locale.ROOT);

        if (!SUPPORTED_ENTITY_TYPES.contains(entityType)) {
            throw new IllegalArgumentException(
                    "Unsupported Razorpay entity type: " + entityType);
        }

        String currency = requireText(
                item.getCurrency(), "Currency")
                .toUpperCase(Locale.ROOT);

        if (!currency.matches("[A-Z]{3}")) {
            throw new IllegalArgumentException(
                    "Currency must be a valid three-letter code.");
        }

        RazorpaySettlementReconRecord record =
                new RazorpaySettlementReconRecord();

        record.setBusinessAccountId(businessAccountId);
        record.setEntityId(entityId);
        record.setEntityType(entityType);

        record.setPaymentId(item.getPaymentId());
        record.setOrderId(item.getOrderId());
        record.setSettlementId(item.getSettlementId());
        record.setSettlementUtr(item.getSettlementUtr());

        record.setAmountPaise(item.getAmount());
        record.setDebitPaise(item.getDebit());
        record.setCreditPaise(item.getCredit());
        record.setFeePaise(item.getFee());
        record.setTaxPaise(item.getTax());

        record.setCurrency(currency);
        record.setOnHold(item.getOnHold());
        record.setSettled(item.getSettled());

        record.setDescription(item.getDescription());
        record.setOrderReceipt(item.getOrderReceipt());

        record.setProviderCreatedAtEpoch(item.getCreatedAt());
        record.setProviderSettledAtEpoch(item.getSettledAt());

        Map<String, Object> rawPayload =
                objectMapper.convertValue(
                        item,
                        new TypeReference<Map<String, Object>>() {}
                );

        record.setRawPayload(rawPayload);

        record.setFirstSeenRunId(reconciliationRunId);
        record.setLastSeenRunId(reconciliationRunId);

        return record;
    }

    private String requireText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " is required.");
        }

        return value.trim();
    }
}
