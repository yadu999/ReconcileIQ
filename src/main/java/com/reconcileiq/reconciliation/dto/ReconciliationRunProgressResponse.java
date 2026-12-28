
package com.reconcileiq.reconciliation.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public class ReconciliationRunProgressResponse {

    private UUID runId;
    private String status;

    private Integer totalRecords;
    private Integer processedRecords;
    private Integer matchedRecords;
    private Integer unmatchedRecords;

    private Double progressPercentage;

    private OffsetDateTime startedAt;
    private OffsetDateTime lastHeartbeatAt;

    private Boolean heartbeatHealthy;

    public ReconciliationRunProgressResponse() {
    }

    public UUID getRunId() {
        return runId;
    }

    public void setRunId(UUID runId) {
        this.runId = runId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getTotalRecords() {
        return totalRecords;
    }

    public void setTotalRecords(Integer totalRecords) {
        this.totalRecords = totalRecords;
    }

    public Integer getProcessedRecords() {
        return processedRecords;
    }

    public void setProcessedRecords(Integer processedRecords) {
        this.processedRecords = processedRecords;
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

    public Double getProgressPercentage() {
        return progressPercentage;
    }

    public void setProgressPercentage(Double progressPercentage) {
        this.progressPercentage = progressPercentage;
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

    public Boolean getHeartbeatHealthy() {
        return heartbeatHealthy;
    }

    public void setHeartbeatHealthy(Boolean heartbeatHealthy) {
        this.heartbeatHealthy = heartbeatHealthy;
    }
}
