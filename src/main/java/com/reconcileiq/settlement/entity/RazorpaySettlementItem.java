
package com.reconcileiq.settlement.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "razorpay_settlement_items",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_settlement_item_payment",
            columnNames = {"business_account_id", "payment_id"}
        )
    }
)
public class RazorpaySettlementItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "business_account_id", nullable = false)
    private UUID businessAccountId;

    @Column(name = "settlement_id", nullable = false)
    private UUID settlementId;

    @Column(name = "payment_id", nullable = false)
    private UUID paymentId;


    @Column(name = "item_type", nullable = false, length = 20)
    private String itemType = "PAYMENT";

    @Column(nullable = false, length = 10)
    private String direction = "CREDIT";

    @Column(name = "provider_reference", length = 150)
    private String providerReference;


    @Column(name = "gross_amount",
            nullable = false, precision = 19, scale = 2)
    private BigDecimal grossAmount;

    @Column(name = "fee_amount",
            nullable = false, precision = 19, scale = 2)
    private BigDecimal feeAmount = BigDecimal.ZERO;

    @Column(name = "tax_amount",
            nullable = false, precision = 19, scale = 2)
    private BigDecimal taxAmount = BigDecimal.ZERO;

    @Column(name = "net_amount",
            nullable = false, precision = 19, scale = 2)
    private BigDecimal netAmount;

    @Column(name = "created_at",
            nullable = false, insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    public RazorpaySettlementItem() {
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

    public UUID getSettlementId() {
        return settlementId;
    }

    public void setSettlementId(UUID settlementId) {
        this.settlementId = settlementId;
    }

    public UUID getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(UUID paymentId) {
        this.paymentId = paymentId;
    }


    public String getItemType() {
        return itemType;
    }

    public void setItemType(String itemType) {
        this.itemType = itemType;
    }

    public String getDirection() {
        return direction;
    }

    public void setDirection(String direction) {
        this.direction = direction;
    }

    public String getProviderReference() {
        return providerReference;
    }

    public void setProviderReference(String providerReference) {
        this.providerReference = providerReference;
    }


    public BigDecimal getGrossAmount() {
        return grossAmount;
    }

    public void setGrossAmount(BigDecimal grossAmount) {
        this.grossAmount = grossAmount;
    }

    public BigDecimal getFeeAmount() {
        return feeAmount;
    }

    public void setFeeAmount(BigDecimal feeAmount) {
        this.feeAmount = feeAmount;
    }

    public BigDecimal getTaxAmount() {
        return taxAmount;
    }

    public void setTaxAmount(BigDecimal taxAmount) {
        this.taxAmount = taxAmount;
    }

    public BigDecimal getNetAmount() {
        return netAmount;
    }

    public void setNetAmount(BigDecimal netAmount) {
        this.netAmount = netAmount;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
