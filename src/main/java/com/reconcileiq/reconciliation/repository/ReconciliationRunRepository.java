
package com.reconcileiq.reconciliation.repository;

import com.reconcileiq.reconciliation.entity.ReconciliationRun;
import com.reconcileiq.reconciliation.projection.ReconciliationDashboardRunMetrics;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReconciliationRunRepository
        extends JpaRepository<ReconciliationRun, UUID> {

    List<ReconciliationRun> findByBusinessAccountIdOrderByCreatedAtDesc(
            UUID businessAccountId);

    List<ReconciliationRun> findByBusinessAccountIdAndRunTypeOrderByCreatedAtDesc(
            UUID businessAccountId,
            String runType);

    Optional<ReconciliationRun> findByBusinessAccountIdAndId(
            UUID businessAccountId,
            UUID id);

    Page<ReconciliationRun> findByBusinessAccountId(
            UUID businessAccountId,
            Pageable pageable);

    Page<ReconciliationRun> findByBusinessAccountIdAndRunType(
            UUID businessAccountId,
            String runType,
            Pageable pageable);

    /**
     * Retrieves paginated reconciliation runs with optional filters.
     */
    @Query(
        value = """
            SELECT *
            FROM reconciliation_runs r
            WHERE r.business_account_id = :businessAccountId
              AND (
                  CAST(:runType AS VARCHAR) IS NULL
                  OR r.run_type = CAST(:runType AS VARCHAR)
              )
              AND (
                  CAST(:status AS VARCHAR) IS NULL
                  OR r.status = CAST(:status AS VARCHAR)
              )
              AND (
                  CAST(:fromDate AS TIMESTAMPTZ) IS NULL
                  OR r.created_at >= CAST(:fromDate AS TIMESTAMPTZ)
              )
              AND (
                  CAST(:toDate AS TIMESTAMPTZ) IS NULL
                  OR r.created_at < CAST(:toDate AS TIMESTAMPTZ)
              )
            ORDER BY r.created_at DESC
            """,
        countQuery = """
            SELECT COUNT(*)
            FROM reconciliation_runs r
            WHERE r.business_account_id = :businessAccountId
              AND (
                  CAST(:runType AS VARCHAR) IS NULL
                  OR r.run_type = CAST(:runType AS VARCHAR)
              )
              AND (
                  CAST(:status AS VARCHAR) IS NULL
                  OR r.status = CAST(:status AS VARCHAR)
              )
              AND (
                  CAST(:fromDate AS TIMESTAMPTZ) IS NULL
                  OR r.created_at >= CAST(:fromDate AS TIMESTAMPTZ)
              )
              AND (
                  CAST(:toDate AS TIMESTAMPTZ) IS NULL
                  OR r.created_at < CAST(:toDate AS TIMESTAMPTZ)
              )
            """,
        nativeQuery = true
    )
    Page<ReconciliationRun> findFilteredRuns(
            @Param("businessAccountId") UUID businessAccountId,
            @Param("runType") String runType,
            @Param("status") String status,
            @Param("fromDate") OffsetDateTime fromDate,
            @Param("toDate") OffsetDateTime toDate,
            Pageable pageable);

    /**
     * Aggregates reconciliation run metrics directly in PostgreSQL.
     */
    @Query(value = """
            SELECT
                COUNT(*) AS "totalRuns",

                COUNT(*) FILTER (
                    WHERE r.status = 'PENDING'
                ) AS "pendingRuns",

                COUNT(*) FILTER (
                    WHERE r.status = 'RUNNING'
                ) AS "runningRuns",

                COUNT(*) FILTER (
                    WHERE r.status = 'COMPLETED'
                ) AS "completedRuns",

                COUNT(*) FILTER (
                    WHERE r.status = 'FAILED'
                ) AS "failedRuns",

                COALESCE(
                    SUM(COALESCE(r.total_records, 0)),
                    0
                ) AS "totalRecords",

                COALESCE(
                    SUM(COALESCE(r.matched_records, 0)),
                    0
                ) AS "matchedRecords",

                COALESCE(
                    SUM(COALESCE(r.unmatched_records, 0)),
                    0
                ) AS "unmatchedRecords",

                COALESCE(
                    AVG(
                        EXTRACT(
                            EPOCH FROM (r.completed_at - r.started_at)
                        )
                    ) FILTER (
                        WHERE r.status = 'COMPLETED'
                          AND r.started_at IS NOT NULL
                          AND r.completed_at IS NOT NULL
                          AND r.completed_at >= r.started_at
                    ),
                    0
                ) AS "averageDurationSeconds",

                COUNT(*) FILTER (
                    WHERE r.status = 'RUNNING'
                      AND COALESCE(
                          r.last_heartbeat_at,
                          r.started_at,
                          r.created_at
                      ) < :staleCutoff
                ) AS "staleRunningRuns",

                COUNT(*) FILTER (
                    WHERE r.status = 'FAILED'
                      AND r.summary ->> 'errorCode' = 'STALE_RUN_RECOVERED'
                ) AS "recoveredStaleRuns"

            FROM reconciliation_runs r
            WHERE r.business_account_id = :businessAccountId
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
    ReconciliationDashboardRunMetrics getDashboardRunMetrics(
            @Param("businessAccountId") UUID businessAccountId,
            @Param("runType") String runType,
            @Param("fromDate") OffsetDateTime fromDate,
            @Param("toDate") OffsetDateTime toDate,
            @Param("staleCutoff") OffsetDateTime staleCutoff);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT r
            FROM ReconciliationRun r
            WHERE r.businessAccountId = :businessAccountId
              AND r.id = :runId
            """)
    Optional<ReconciliationRun> findForUpdate(
            @Param("businessAccountId") UUID businessAccountId,
            @Param("runId") UUID runId);

    @Modifying
    @Query(value = """
            UPDATE reconciliation_runs
            SET last_heartbeat_at = CURRENT_TIMESTAMP
            WHERE business_account_id = :businessAccountId
              AND id = :runId
              AND status = 'RUNNING'
            """, nativeQuery = true)
    int updateHeartbeat(
            @Param("businessAccountId") UUID businessAccountId,
            @Param("runId") UUID runId);

    @Modifying
    @Query(value = """
            UPDATE reconciliation_runs
            SET total_records = :total
            WHERE business_account_id = :businessAccountId
              AND id = :runId
              AND status = 'RUNNING'
            """, nativeQuery = true)
    int initializeProgress(
            @Param("businessAccountId") UUID businessAccountId,
            @Param("runId") UUID runId,
            @Param("total") int total);

    @Modifying
    @Query(value = """
            UPDATE reconciliation_runs
            SET matched_records = matched_records + :matchedIncrement,
                unmatched_records = unmatched_records + :unmatchedIncrement,
                last_heartbeat_at = CURRENT_TIMESTAMP
            WHERE business_account_id = :businessAccountId
              AND id = :runId
              AND status = 'RUNNING'
            """, nativeQuery = true)
    int recordProcessedPayment(
            @Param("businessAccountId") UUID businessAccountId,
            @Param("runId") UUID runId,
            @Param("matchedIncrement") int matchedIncrement,
            @Param("unmatchedIncrement") int unmatchedIncrement);

    @Modifying
    @Query(value = """
            UPDATE reconciliation_runs
            SET status = 'FAILED',
                completed_at = CURRENT_TIMESTAMP,
                summary = COALESCE(summary, '{}'::jsonb)
                    || jsonb_build_object(
                        'errorCode', 'STALE_RUN_RECOVERED',
                        'message', 'Run exceeded the maximum allowed duration',
                        'recoveredAt', CURRENT_TIMESTAMP
                    )
            WHERE status = 'RUNNING'
              AND COALESCE(
                    last_heartbeat_at,
                    started_at,
                    created_at
                  ) < :cutoff
            """, nativeQuery = true)
    int recoverStaleRuns(
            @Param("cutoff") OffsetDateTime cutoff);
}
