
package com.reconcileiq.settlement.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public class CreateSettlementRequest {

    private String razorpaySettlementId;

    private BigDecimal grossAmount;

    private BigDecimal feeAmount = BigDecimal.ZERO;

    private BigDecimal taxAmount = BigDecimal.ZERO;

    private BigDecimal netAmount;

    private String currency = "INR";

    private OffsetDateTime settledAt;

    private List<SettlementItemRequest> items;

    public CreateSettlementRequest() {
    }

    public String getRazorpaySettlementId() {
        return razorpaySettlementId;
    }

    public void setRazorpaySettlementId(String razorpaySettlementId) {
        this.razorpaySettlementId = razorpaySettlementId;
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

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public OffsetDateTime getSettledAt() {
        return settledAt;
    }

    public void setSettledAt(OffsetDateTime settledAt) {
        this.settledAt = settledAt;
    }

    public List<SettlementItemRequest> getItems() {
        return items;
    }

    public void setItems(List<SettlementItemRequest> items) {
        this.items = items;
    }

    public static class SettlementItemRequest {

        private String itemType;

        private String direction;

        private UUID paymentId;

        private String providerReference;

        private BigDecimal grossAmount;

        private BigDecimal feeAmount = BigDecimal.ZERO;

        private BigDecimal taxAmount = BigDecimal.ZERO;

        private BigDecimal netAmount;

        public SettlementItemRequest() {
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

        public UUID getPaymentId() {
            return paymentId;
        }

        public void setPaymentId(UUID paymentId) {
            this.paymentId = paymentId;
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
    }
}
