
package com.reconcileiq.settlement.dto;

import com.reconcileiq.settlement.entity.RazorpaySettlementReconRecord;

import java.time.OffsetDateTime;
import java.util.UUID;

public class RazorpaySettlementReconRecordResponse {

    private UUID id;
    private UUID businessAccountId;
    private String entityId;
    private String entityType;
    private String paymentId;
    private String orderId;
    private String settlementId;
    private String settlementUtr;
    private Long amountPaise;
    private Long debitPaise;
    private Long creditPaise;
    private Long feePaise;
    private Long taxPaise;
    private String currency;
    private Boolean onHold;
    private Boolean settled;
    private String description;
    private String orderReceipt;
    private Long providerCreatedAtEpoch;
    private Long providerSettledAtEpoch;
    private UUID firstSeenRunId;
    private UUID lastSeenRunId;
    private OffsetDateTime firstSeenAt;
    private OffsetDateTime lastSeenAt;

    public RazorpaySettlementReconRecordResponse() {
    }

    public static RazorpaySettlementReconRecordResponse from(
            RazorpaySettlementReconRecord record) {

        RazorpaySettlementReconRecordResponse response =
                new RazorpaySettlementReconRecordResponse();

        response.setId(record.getId());
        response.setBusinessAccountId(record.getBusinessAccountId());
        response.setEntityId(record.getEntityId());
        response.setEntityType(record.getEntityType());
        response.setPaymentId(record.getPaymentId());
        response.setOrderId(record.getOrderId());
        response.setSettlementId(record.getSettlementId());
        response.setSettlementUtr(record.getSettlementUtr());
        response.setAmountPaise(record.getAmountPaise());
        response.setDebitPaise(record.getDebitPaise());
        response.setCreditPaise(record.getCreditPaise());
        response.setFeePaise(record.getFeePaise());
        response.setTaxPaise(record.getTaxPaise());
        response.setCurrency(record.getCurrency());
        response.setOnHold(record.getOnHold());
        response.setSettled(record.getSettled());
        response.setDescription(record.getDescription());
        response.setOrderReceipt(record.getOrderReceipt());
        response.setProviderCreatedAtEpoch(record.getProviderCreatedAtEpoch());
        response.setProviderSettledAtEpoch(record.getProviderSettledAtEpoch());
        response.setFirstSeenRunId(record.getFirstSeenRunId());
        response.setLastSeenRunId(record.getLastSeenRunId());
        response.setFirstSeenAt(record.getFirstSeenAt());
        response.setLastSeenAt(record.getLastSeenAt());

        return response;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getBusinessAccountId() { return businessAccountId; }
    public void setBusinessAccountId(UUID businessAccountId) {
        this.businessAccountId = businessAccountId;
    }

    public String getEntityId() { return entityId; }
    public void setEntityId(String entityId) { this.entityId = entityId; }

    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }

    public String getPaymentId() { return paymentId; }
    public void setPaymentId(String paymentId) { this.paymentId = paymentId; }

    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }

    public String getSettlementId() { return settlementId; }
    public void setSettlementId(String settlementId) { this.settlementId = settlementId; }

    public String getSettlementUtr() { return settlementUtr; }
    public void setSettlementUtr(String settlementUtr) {
        this.settlementUtr = settlementUtr;
    }

    public Long getAmountPaise() { return amountPaise; }
    public void setAmountPaise(Long amountPaise) { this.amountPaise = amountPaise; }

    public Long getDebitPaise() { return debitPaise; }
    public void setDebitPaise(Long debitPaise) { this.debitPaise = debitPaise; }

    public Long getCreditPaise() { return creditPaise; }
    public void setCreditPaise(Long creditPaise) { this.creditPaise = creditPaise; }

    public Long getFeePaise() { return feePaise; }
    public void setFeePaise(Long feePaise) { this.feePaise = feePaise; }

    public Long getTaxPaise() { return taxPaise; }
    public void setTaxPaise(Long taxPaise) { this.taxPaise = taxPaise; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public Boolean getOnHold() { return onHold; }
    public void setOnHold(Boolean onHold) { this.onHold = onHold; }

    public Boolean getSettled() { return settled; }
    public void setSettled(Boolean settled) { this.settled = settled; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getOrderReceipt() { return orderReceipt; }
    public void setOrderReceipt(String orderReceipt) {
        this.orderReceipt = orderReceipt;
    }

    public Long getProviderCreatedAtEpoch() { return providerCreatedAtEpoch; }
    public void setProviderCreatedAtEpoch(Long providerCreatedAtEpoch) {
        this.providerCreatedAtEpoch = providerCreatedAtEpoch;
    }

    public Long getProviderSettledAtEpoch() { return providerSettledAtEpoch; }
    public void setProviderSettledAtEpoch(Long providerSettledAtEpoch) {
        this.providerSettledAtEpoch = providerSettledAtEpoch;
    }

    public UUID getFirstSeenRunId() { return firstSeenRunId; }
    public void setFirstSeenRunId(UUID firstSeenRunId) {
        this.firstSeenRunId = firstSeenRunId;
    }

    public UUID getLastSeenRunId() { return lastSeenRunId; }
    public void setLastSeenRunId(UUID lastSeenRunId) {
        this.lastSeenRunId = lastSeenRunId;
    }

    public OffsetDateTime getFirstSeenAt() { return firstSeenAt; }
    public void setFirstSeenAt(OffsetDateTime firstSeenAt) {
        this.firstSeenAt = firstSeenAt;
    }

    public OffsetDateTime getLastSeenAt() { return lastSeenAt; }
    public void setLastSeenAt(OffsetDateTime lastSeenAt) {
        this.lastSeenAt = lastSeenAt;
    }
}
