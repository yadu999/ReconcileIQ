
package com.reconcileiq.settlement.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class RazorpaySettlementCollectionResponse {

    private String entity;
    private int count;

    @JsonProperty("items")
    private List<RazorpaySettlementResponse> items;

    @JsonProperty("has_more")
    private boolean hasMore;

    public RazorpaySettlementCollectionResponse() {
    }

    public String getEntity() {
        return entity;
    }

    public void setEntity(String entity) {
        this.entity = entity;
    }

    public int getCount() {
        return count;
    }

    public void setCount(int count) {
        this.count = count;
    }

    public List<RazorpaySettlementResponse> getItems() {
        return items;
    }

    public void setItems(List<RazorpaySettlementResponse> items) {
        this.items = items;
    }

    public boolean isHasMore() {
        return hasMore;
    }

    public void setHasMore(boolean hasMore) {
        this.hasMore = hasMore;
    }
}
