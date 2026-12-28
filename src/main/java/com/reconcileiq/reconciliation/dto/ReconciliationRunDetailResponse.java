
package com.reconcileiq.reconciliation.dto;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

public class ReconciliationRunDetailResponse {

    private UUID id;
    private UUID businessAccountId;
    private String runType;
    private String status;

    private OffsetDateTime startedAt;
    private OffsetDateTime lastHeartbeatAt;
    private OffsetDateTime completedAt;
    private OffsetDateTime createdAt;

    private Integer totalRecords;
    private Integer matchedRecords;
    private Integer unmatchedRecords;

    private Map<String, Object> summary;

    public ReconciliationRunDetailResponse() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getBusinessAccountId() {
        return businessAccountId;
    }

    public void setBusinessAccountId(UUID businessAccountId) {
        this.businessAccountId = businessAccountId;
    }

    public String getRunType() {
        return runType;
    }

    public void setRunType(String runType) {
        this.runType = runType;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public OffsetDateTime getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(OffsetDateTime startedAt) {
        this.startedAt = startedAt;
    }

    public OffsetDateTime getLastHeartbeatAt() {
        return lastHeartbeatAt;
    }

    public void setLastHeartbeatAt(OffsetDateTime lastHeartbeatAt) {
        this.lastHeartbeatAt = lastHeartbeatAt;
    }

    public OffsetDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(OffsetDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Integer getTotalRecords() {
        return totalRecords;
    }

    public void setTotalRecords(Integer totalRecords) {
        this.totalRecords = totalRecords;
    }

    public Integer getMatchedRecords() {
        return matchedRecords;
    }

    public void setMatchedRecords(Integer matchedRecords) {
        this.matchedRecords = matchedRecords;
    }

    public Integer getUnmatchedRecords() {
        return unmatchedRecords;
    }

    public void setUnmatchedRecords(Integer unmatchedRecords) {
        this.unmatchedRecords = unmatchedRecords;
    }

    public Map<String, Object> getSummary() {
        return summary;
    }

    public void setSummary(Map<String, Object> summary) {
        this.summary = summary;
    }
}
