
package com.reconcileiq.reconciliation.repository;

import com.reconcileiq.reconciliation.entity.ReconciliationException;
import com.reconcileiq.reconciliation.projection.ReconciliationDashboardExceptionMetrics;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReconciliationExceptionRepository
        extends JpaRepository<ReconciliationException, UUID> {

    List<ReconciliationException> findByBusinessAccountId(
            UUID businessAccountId);

    List<ReconciliationException> findByBusinessAccountIdOrderByCreatedAtDesc(
            UUID businessAccountId);

    List<ReconciliationException> findByReconciliationRunId(
            UUID reconciliationRunId);

    List<ReconciliationException> findByBusinessAccountIdAndStatus(
            UUID businessAccountId,
            String status);

    List<ReconciliationException> findByBusinessAccountIdAndStatusOrderByCreatedAtDesc(
            UUID businessAccountId,
            String status);

    Optional<ReconciliationException> findByIdAndBusinessAccountId(
            UUID id,
            UUID businessAccountId);

    boolean existsByBusinessAccountIdAndPaymentIdAndExceptionTypeAndStatusIn(
            UUID businessAccountId,
            UUID paymentId,
            String exceptionType,
            List<String> statuses
    );

    /**
     * Aggregates exception statistics directly in PostgreSQL.
     *
     * Date filters are applied to the associated reconciliation run's
     * created_at timestamp, keeping dashboard filtering consistent.
     */
    @Query(value = """
            SELECT
                COUNT(e.id) AS "totalExceptions",

                COUNT(e.id) FILTER (
                    WHERE e.status = 'OPEN'
                ) AS "openExceptions",

                COUNT(e.id) FILTER (
                    WHERE e.status = 'INVESTIGATING'
                ) AS "investigatingExceptions",

                COUNT(e.id) FILTER (
                    WHERE e.status = 'RESOLVED'
                ) AS "resolvedExceptions",

                COUNT(e.id) FILTER (
                    WHERE e.status = 'IGNORED'
                ) AS "ignoredExceptions"

            FROM reconciliation_exceptions e

            LEFT JOIN reconciliation_runs r
                ON r.id = e.reconciliation_run_id
               AND r.business_account_id = e.business_account_id

            WHERE e.business_account_id = :businessAccountId

              AND (
                  CAST(:runType AS VARCHAR) IS NULL
                  OR r.run_type = CAST(:runType AS VARCHAR)
              )

              AND (
                  CAST(:fromDate AS TIMESTAMPTZ) IS NULL
                  OR r.created_at >= CAST(:fromDate AS TIMESTAMPTZ)
              )

              AND (
                  CAST(:toDate AS TIMESTAMPTZ) IS NULL
                  OR r.created_at < CAST(:toDate AS TIMESTAMPTZ)
              )
            """, nativeQuery = true)
    ReconciliationDashboardExceptionMetrics getDashboardExceptionMetrics(
            @Param("businessAccountId") UUID businessAccountId,
            @Param("runType") String runType,
            @Param("fromDate") OffsetDateTime fromDate,
            @Param("toDate") OffsetDateTime toDate);
}
