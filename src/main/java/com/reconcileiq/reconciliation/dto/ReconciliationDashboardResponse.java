
package com.reconcileiq.reconciliation.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class ReconciliationDashboardResponse {

    private RunStatistics runStatistics;
    private MatchingStatistics matchingStatistics;
    private Reliability reliability;
    private ExceptionStatistics exceptionStatistics;
    private OperationalHealth operationalHealth;
    private OffsetDateTime generatedAt;

    public ReconciliationDashboardResponse() {
    }

    public RunStatistics getRunStatistics() {
        return runStatistics;
    }

    public void setRunStatistics(RunStatistics runStatistics) {
        this.runStatistics = runStatistics;
    }

    public MatchingStatistics getMatchingStatistics() {
        return matchingStatistics;
    }

    public void setMatchingStatistics(MatchingStatistics matchingStatistics) {
        this.matchingStatistics = matchingStatistics;
    }

    public Reliability getReliability() {
        return reliability;
    }

    public void setReliability(Reliability reliability) {
        this.reliability = reliability;
    }

    public ExceptionStatistics getExceptionStatistics() {
        return exceptionStatistics;
    }

    public void setExceptionStatistics(ExceptionStatistics exceptionStatistics) {
        this.exceptionStatistics = exceptionStatistics;
    }

    public OperationalHealth getOperationalHealth() {
        return operationalHealth;
    }

    public void setOperationalHealth(OperationalHealth operationalHealth) {
        this.operationalHealth = operationalHealth;
    }

    public OffsetDateTime getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(OffsetDateTime generatedAt) {
        this.generatedAt = generatedAt;
    }

    public static class RunStatistics {

        private Long totalRuns;
        private Long pendingRuns;
        private Long runningRuns;
        private Long completedRuns;
        private Long failedRuns;

        public Long getTotalRuns() {
            return totalRuns;
        }

        public void setTotalRuns(Long totalRuns) {
            this.totalRuns = totalRuns;
        }

        public Long getPendingRuns() {
            return pendingRuns;
        }

        public void setPendingRuns(Long pendingRuns) {
            this.pendingRuns = pendingRuns;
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
    }

    public static class MatchingStatistics {

        private Long totalRecords;
        private Long matchedRecords;
        private Long unmatchedRecords;
        private BigDecimal matchingRate;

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

        public BigDecimal getMatchingRate() {
            return matchingRate;
        }

        public void setMatchingRate(BigDecimal matchingRate) {
            this.matchingRate = matchingRate;
        }
    }

    public static class Reliability {

        private BigDecimal successRate;
        private BigDecimal averageDurationSeconds;

        public BigDecimal getSuccessRate() {
            return successRate;
        }

        public void setSuccessRate(BigDecimal successRate) {
            this.successRate = successRate;
        }

        public BigDecimal getAverageDurationSeconds() {
            return averageDurationSeconds;
        }

        public void setAverageDurationSeconds(
                BigDecimal averageDurationSeconds) {
            this.averageDurationSeconds = averageDurationSeconds;
        }
    }

    public static class ExceptionStatistics {

        private Long totalExceptions;
        private Long openExceptions;
        private Long investigatingExceptions;
        private Long resolvedExceptions;
        private Long ignoredExceptions;

        public Long getTotalExceptions() {
            return totalExceptions;
        }

        public void setTotalExceptions(Long totalExceptions) {
            this.totalExceptions = totalExceptions;
        }

        public Long getOpenExceptions() {
            return openExceptions;
        }

        public void setOpenExceptions(Long openExceptions) {
            this.openExceptions = openExceptions;
        }

        public Long getInvestigatingExceptions() {
            return investigatingExceptions;
        }

        public void setInvestigatingExceptions(Long investigatingExceptions) {
            this.investigatingExceptions = investigatingExceptions;
        }

        public Long getResolvedExceptions() {
            return resolvedExceptions;
        }

        public void setResolvedExceptions(Long resolvedExceptions) {
            this.resolvedExceptions = resolvedExceptions;
        }

        public Long getIgnoredExceptions() {
            return ignoredExceptions;
        }

        public void setIgnoredExceptions(Long ignoredExceptions) {
            this.ignoredExceptions = ignoredExceptions;
        }
    }

    public static class OperationalHealth {

        private Long staleRunningRuns;
        private Long recoveredStaleRuns;

        public Long getStaleRunningRuns() {
            return staleRunningRuns;
        }

        public void setStaleRunningRuns(Long staleRunningRuns) {
            this.staleRunningRuns = staleRunningRuns;
        }

        public Long getRecoveredStaleRuns() {
            return recoveredStaleRuns;
        }

        public void setRecoveredStaleRuns(Long recoveredStaleRuns) {
            this.recoveredStaleRuns = recoveredStaleRuns;
        }
    }
}
