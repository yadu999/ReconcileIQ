
package com.reconcileiq.reconciliation.projection;

import java.math.BigDecimal;

public interface ReconciliationDashboardRunMetrics {

    Long getTotalRuns();

    Long getPendingRuns();

    Long getRunningRuns();

    Long getCompletedRuns();

    Long getFailedRuns();

    Long getTotalRecords();

    Long getMatchedRecords();

    Long getUnmatchedRecords();

    Long getStaleRunningRuns();

    Long getRecoveredStaleRuns();

    BigDecimal getAverageDurationSeconds();
}
