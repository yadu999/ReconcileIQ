package com.reconcileiq.settlement.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class RazorpaySettlementReconCollectionResponse {

    private String entity;

    private Integer count;

    private List<RazorpaySettlementReconItem> items;

    @JsonProperty("has_more")
    private Boolean hasMore;

    public RazorpaySettlementReconCollectionResponse() {
    }

    public String getEntity() {
        return entity;
    }

    public void setEntity(String entity) {
        this.entity = entity;
    }

    public Integer getCount() {
        return count;
    }

    public void setCount(Integer count) {
        this.count = count;
    }

    public List<RazorpaySettlementReconItem> getItems() {
        return items;
    }

    public void setItems(List<RazorpaySettlementReconItem> items) {
        this.items = items;
    }

    public Boolean getHasMore() {
        return hasMore;
    }

    public void setHasMore(Boolean hasMore) {
        this.hasMore = hasMore;
    }
}