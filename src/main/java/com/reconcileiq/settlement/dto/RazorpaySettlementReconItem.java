
package com.reconcileiq.settlement.dto;

import com.fasterxml.jackson.annotation.JsonAnyGetter;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.LinkedHashMap;
import java.util.Map;

@JsonIgnoreProperties(ignoreUnknown = false)
public class RazorpaySettlementReconItem {

    @JsonProperty("entity_id")
    private String entityId;

    private String type;

    private Long debit;

    private Long credit;

    private Long amount;

    private String currency;

    private Long fee;

    private Long tax;

    @JsonProperty("on_hold")
    private Boolean onHold;

    private Boolean settled;

    @JsonProperty("created_at")
    private Long createdAt;

    @JsonProperty("settled_at")
    private Long settledAt;

    @JsonProperty("settlement_id")
    private String settlementId;

    private String description;

    @JsonProperty("payment_id")
    private String paymentId;

    @JsonProperty("settlement_utr")
    private String settlementUtr;

    @JsonProperty("order_id")
    private String orderId;

    @JsonProperty("order_receipt")
    private String orderReceipt;

    // Preserve all additional fields returned by Razorpay.
    private final Map<String, Object> additionalProperties =
            new LinkedHashMap<>();

    @JsonAnySetter
    public void addAdditionalProperty(String name, Object value) {
        additionalProperties.put(name, value);
    }

    @JsonAnyGetter
    public Map<String, Object> getAdditionalProperties() {
        return additionalProperties;
    }

    public String getEntityId() {
        return entityId;
    }

    public void setEntityId(String entityId) {
        this.entityId = entityId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Long getDebit() {
        return debit;
    }

    public void setDebit(Long debit) {
        this.debit = debit;
    }

    public Long getCredit() {
        return credit;
    }

    public void setCredit(Long credit) {
        this.credit = credit;
    }

    public Long getAmount() {
        return amount;
    }

    public void setAmount(Long amount) {
        this.amount = amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public Long getFee() {
        return fee;
    }

    public void setFee(Long fee) {
        this.fee = fee;
    }

    public Long getTax() {
        return tax;
    }

    public void setTax(Long tax) {
        this.tax = tax;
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

    public Long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Long createdAt) {
        this.createdAt = createdAt;
    }

    public Long getSettledAt() {
        return settledAt;
    }

    public void setSettledAt(Long settledAt) {
        this.settledAt = settledAt;
    }

    public String getSettlementId() {
        return settlementId;
    }

    public void setSettlementId(String settlementId) {
        this.settlementId = settlementId;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(String paymentId) {
        this.paymentId = paymentId;
    }

    public String getSettlementUtr() {
        return settlementUtr;
    }

    public void setSettlementUtr(String settlementUtr) {
        this.settlementUtr = settlementUtr;
    }

    public String getOrderId() {
        return orderId;
    }

    public void setOrderId(String orderId) {
        this.orderId = orderId;
    }

    public String getOrderReceipt() {
        return orderReceipt;
    }

    public void setOrderReceipt(String orderReceipt) {
        this.orderReceipt = orderReceipt;
    }
}
