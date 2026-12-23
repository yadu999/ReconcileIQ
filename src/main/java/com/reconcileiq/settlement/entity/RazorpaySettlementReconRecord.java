
package com.reconcileiq.settlement.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(
    name = "razorpay_settlement_recon_records",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_recon_records_provider_entity",
            columnNames = {
                "business_account_id",
                "entity_type",
                "entity_id"
            }
        )
    },
    indexes = {
        @Index(
            name = "idx_recon_records_business_settlement",
            columnList = "business_account_id, settlement_id"
        ),
        @Index(
            name = "idx_recon_records_business_payment",
            columnList = "business_account_id, payment_id"
        ),
        @Index(
            name = "idx_recon_records_business_order",
            columnList = "business_account_id, order_id"
        ),
        @Index(
            name = "idx_recon_records_business_created",
            columnList = "business_account_id, provider_created_at_epoch"
        ),
        @Index(
            name = "idx_recon_records_business_last_seen",
            columnList = "business_account_id, last_seen_at"
        )
    }
)
public class RazorpaySettlementReconRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "business_account_id", nullable = false)
    private UUID businessAccountId;

    @Column(name = "entity_id", nullable = false, length = 150)
    private String entityId;

    @Column(name = "entity_type", nullable = false, length = 30)
    private String entityType;

    @Column(name = "payment_id", length = 150)
    private String paymentId;

    @Column(name = "order_id", length = 150)
    private String orderId;

    @Column(name = "settlement_id", length = 150)
    private String settlementId;

    @Column(name = "settlement_utr", length = 150)
    private String settlementUtr;

    @Column(name = "amount_paise")
    private Long amountPaise;

    @Column(name = "debit_paise")
    private Long debitPaise;

    @Column(name = "credit_paise")
    private Long creditPaise;

    @Column(name = "fee_paise")
    private Long feePaise;

    @Column(name = "tax_paise")
    private Long taxPaise;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "on_hold")
    private Boolean onHold;

    @Column
    private Boolean settled;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "order_receipt", length = 150)
    private String orderReceipt;

    @Column(name = "provider_created_at_epoch")
    private Long providerCreatedAtEpoch;

    @Column(name = "provider_settled_at_epoch")
    private Long providerSettledAtEpoch;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(
        name = "raw_payload",
        nullable = false,
        columnDefinition = "jsonb"
    )
    private Map<String, Object> rawPayload = new HashMap<>();

    @Column(name = "first_seen_run_id", nullable = false)
    private UUID firstSeenRunId;

    @Column(name = "last_seen_run_id", nullable = false)
    private UUID lastSeenRunId;

    @Column(
        name = "first_seen_at",
        nullable = false,
        insertable = false,
        updatable = false
    )
    private OffsetDateTime firstSeenAt;

    @Column(
        name = "last_seen_at",
        nullable = false,
        insertable = false,
        updatable = false
    )
    private OffsetDateTime lastSeenAt;

    public RazorpaySettlementReconRecord() {
    }

    public UUID getId() {
        return id;
    }

    public UUID getBusinessAccountId() {
        return businessAccountId;
    }

    public void setBusinessAccountId(UUID businessAccountId) {
        this.businessAccountId = businessAccountId;
    }

    public String getEntityId() {
        return entityId;
    }

    public void setEntityId(String entityId) {
        this.entityId = entityId;
    }

    public String getEntityType() {
        return entityType;
    }

    public void setEntityType(String entityType) {
        this.entityType = entityType;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(String paymentId) {
        this.paymentId = paymentId;
    }

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public String getSettlementId() {
        return settlementId;
    }

    public void setSettlementId(String settlementId) {
        this.settlementId = settlementId;
    }

    public String getSettlementUtr() {
        return settlementUtr;
    }

    public void setSettlementUtr(String settlementUtr) {
        this.settlementUtr = settlementUtr;
    }

    public Long getAmountPaise() {
        return amountPaise;
    }

    public void setAmountPaise(Long amountPaise) {
        this.amountPaise = amountPaise;
    }

    public Long getDebitPaise() {
        return debitPaise;
    }

    public void setDebitPaise(Long debitPaise) {
        this.debitPaise = debitPaise;
    }

    public Long getCreditPaise() {
        return creditPaise;
    }

    public void setCreditPaise(Long creditPaise) {
        this.creditPaise = creditPaise;
    }

    public Long getFeePaise() {
        return feePaise;
    }

    public void setFeePaise(Long feePaise) {
        this.feePaise = feePaise;
    }

    public Long getTaxPaise() {
        return taxPaise;
    }

    public void setTaxPaise(Long taxPaise) {
        this.taxPaise = taxPaise;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public Boolean getOnHold() {
        return onHold;
    }

    public void setOnHold(Boolean onHold) {
        this.onHold = onHold;
    }

    public Boolean getSettled() {
        return settled;
    }

    public void setSettled(Boolean settled) {
        this.settled = settled;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getOrderReceipt() {
        return orderReceipt;
    }

    public void setOrderReceipt(String orderReceipt) {
        this.orderReceipt = orderReceipt;
    }

    public Long getProviderCreatedAtEpoch() {
        return providerCreatedAtEpoch;
    }

    public void setProviderCreatedAtEpoch(Long providerCreatedAtEpoch) {
        this.providerCreatedAtEpoch = providerCreatedAtEpoch;
    }

    public Long getProviderSettledAtEpoch() {
        return providerSettledAtEpoch;
    }

    public void setProviderSettledAtEpoch(Long providerSettledAtEpoch) {
        this.providerSettledAtEpoch = providerSettledAtEpoch;
    }

    public Map<String, Object> getRawPayload() {
        return rawPayload;
    }

    public void setRawPayload(Map<String, Object> rawPayload) {
        this.rawPayload = rawPayload;
    }

    public UUID getFirstSeenRunId() {
        return firstSeenRunId;
    }

    public void setFirstSeenRunId(UUID firstSeenRunId) {
        this.firstSeenRunId = firstSeenRunId;
    }

    public UUID getLastSeenRunId() {
        return lastSeenRunId;
    }

    public void setLastSeenRunId(UUID lastSeenRunId) {
        this.lastSeenRunId = lastSeenRunId;
    }

    public OffsetDateTime getFirstSeenAt() {
        return firstSeenAt;
    }

    public OffsetDateTime getLastSeenAt() {
        return lastSeenAt;
    }
}
