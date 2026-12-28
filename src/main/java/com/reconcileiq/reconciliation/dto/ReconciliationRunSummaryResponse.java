
package com.reconcileiq.reconciliation.dto;

public class ReconciliationRunSummaryResponse {

    private Long totalRuns;
    private Long runningRuns;
    private Long completedRuns;
    private Long failedRuns;

    private Long totalRecords;
    private Long matchedRecords;
    private Long unmatchedRecords;

    public ReconciliationRunSummaryResponse() {
    }

    public Long getTotalRuns() {
        return totalRuns;
    }

    public void setTotalRuns(Long totalRuns) {
        this.totalRuns = totalRuns;
    }

    public Long getRunningRuns() {
        return runningRuns;
    }

    public void setRunningRuns(Long runningRuns) {
        this.runningRuns = runningRuns;
    }

    public Long getCompletedRuns() {
        return completedRuns;
    }

    public void setCompletedRuns(Long completedRuns) {
        this.completedRuns = completedRuns;
    }

    public Long getFailedRuns() {
        return failedRuns;
    }

    public void setFailedRuns(Long failedRuns) {
        this.failedRuns = failedRuns;
    }

    public Long getTotalRecords() {
        return totalRecords;
    }

    public void setTotalRecords(Long totalRecords) {
        this.totalRecords = totalRecords;
    }

    public Long getMatchedRecords() {
        return matchedRecords;
    }

    public void setMatchedRecords(Long matchedRecords) {
        this.matchedRecords = matchedRecords;
    }

    public Long getUnmatchedRecords() {
        return unmatchedRecords;
    }

    public void setUnmatchedRecords(Long unmatchedRecords) {
        this.unmatchedRecords = unmatchedRecords;
    }
}
