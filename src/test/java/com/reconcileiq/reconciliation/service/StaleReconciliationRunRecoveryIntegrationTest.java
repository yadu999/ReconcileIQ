
package com.reconcileiq.reconciliation.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "razorpay.api.key-id=test_key",
        "razorpay.api.key-secret=test_secret",
        "reconciliation.stale-run-recovery.timeout-minutes=30",
        "reconciliation.stale-run-recovery.interval-ms=3600000"
})
class StaleReconciliationRunRecoveryIntegrationTest {

    @Autowired
    private StaleReconciliationRunRecoveryService recoveryService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldRecoverOnlyStaleRunningRuns() {

        UUID businessAccountId = UUID.randomUUID();

        UUID staleRunId = UUID.randomUUID();
        UUID recentRunId = UUID.randomUUID();
        UUID activeHeartbeatRunId = UUID.randomUUID();
        UUID completedRunId = UUID.randomUUID();

        try {
            createBusinessAccount(businessAccountId);

            OffsetDateTime now = OffsetDateTime.now();

            // Old run with an old heartbeat: must be recovered.
            createRun(
                    staleRunId,
                    businessAccountId,
                    "RUNNING",
                    now.minusHours(2),
                    now.minusHours(2)
            );

            // Recent run with a recent heartbeat: must remain active.
            createRun(
                    recentRunId,
                    businessAccountId,
                    "RUNNING",
                    now.minusMinutes(5),
                    now.minusMinutes(5)
            );

            // Old run with a fresh heartbeat: must remain active.
            createRun(
                    activeHeartbeatRunId,
                    businessAccountId,
                    "RUNNING",
                    now.minusHours(2),
                    now.minusMinutes(5)
            );

            // Completed runs must never be modified.
            createRun(
                    completedRunId,
                    businessAccountId,
                    "COMPLETED",
                    now.minusHours(2),
                    now.minusHours(2)
            );

            recoveryService.recoverStaleRuns();

            // Old heartbeat should cause recovery.
            assertEquals(
                    "FAILED",
                    getRunStatus(staleRunId)
            );

            // Recent run should remain active.
            assertEquals(
                    "RUNNING",
                    getRunStatus(recentRunId)
            );

            // Fresh heartbeat should protect an old run.
            assertEquals(
                    "RUNNING",
                    getRunStatus(activeHeartbeatRunId)
            );

            // Completed run should remain unchanged.
            assertEquals(
                    "COMPLETED",
                    getRunStatus(completedRunId)
            );

            // Verify recovery reason was recorded in JSONB.
            String errorCode = jdbcTemplate.queryForObject("""
                    SELECT summary ->> 'errorCode'
                    FROM reconciliation_runs
                    WHERE id = ?
                    """,
                    String.class,
                    staleRunId
            );

            assertEquals("STALE_RUN_RECOVERED", errorCode);

            // Verify completion timestamp was populated.
            Timestamp completedAt = jdbcTemplate.queryForObject("""
                    SELECT completed_at
                    FROM reconciliation_runs
                    WHERE id = ?
                    """,
                    Timestamp.class,
                    staleRunId
            );

            assertNotNull(completedAt);

        } finally {
            jdbcTemplate.update("""
                    DELETE FROM reconciliation_runs
                    WHERE business_account_id = ?
                    """, businessAccountId);

            jdbcTemplate.update("""
                    DELETE FROM business_accounts
                    WHERE id = ?
                    """, businessAccountId);
        }
    }

    private void createBusinessAccount(UUID businessAccountId) {

        jdbcTemplate.update("""
                INSERT INTO business_accounts
                    (id, business_name, legal_name, email)
                VALUES (?, ?, ?, ?)
                """,
                businessAccountId,
                "Stale Recovery Test Store",
                "Stale Recovery Test Store",
                "stale-recovery-" + businessAccountId + "@test.local"
        );
    }

    private void createRun(
            UUID runId,
            UUID businessAccountId,
            String status,
            OffsetDateTime startedAt,
            OffsetDateTime heartbeatAt) {

        jdbcTemplate.update("""
                INSERT INTO reconciliation_runs
                    (id, business_account_id, run_type, status,
                     started_at, last_heartbeat_at,
                     total_records, matched_records,
                     unmatched_records, summary)
                VALUES (?, ?, 'RAZORPAY', ?, ?, ?, 0, 0, 0, '{}'::jsonb)
                """,
                runId,
                businessAccountId,
                status,
                Timestamp.from(startedAt.toInstant()),
                Timestamp.from(heartbeatAt.toInstant())
        );
    }

    private String getRunStatus(UUID runId) {

        return jdbcTemplate.queryForObject("""
                SELECT status
                FROM reconciliation_runs
                WHERE id = ?
                """,
                String.class,
                runId
        );
    }
}
