
package com.reconcileiq.reconciliation.projection;

public interface ReconciliationDashboardExceptionMetrics {

    Long getTotalExceptions();

    Long getOpenExceptions();

    Long getInvestigatingExceptions();

    Long getResolvedExceptions();

    Long getIgnoredExceptions();
}
