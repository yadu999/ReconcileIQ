
package com.reconcileiq.ledger.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "razorpay.api.key-id=test_key",
        "razorpay.api.key-secret=test_secret"
})
class JournalPostingConcurrencyIntegrationTest {

    private static final int TIMEOUT_SECONDS = 10;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldPreventConcurrentDuplicatePaymentJournalEntries()
            throws Exception {

        assertConcurrentDuplicateRejected("PAYMENT");
    }

    @Test
    void shouldPreventConcurrentDuplicateSettlementJournalEntries()
            throws Exception {

        assertConcurrentDuplicateRejected("SETTLEMENT");
    }

    private void assertConcurrentDuplicateRejected(String referenceType)
            throws Exception {

        UUID businessAccountId = UUID.randomUUID();
        UUID referenceId = UUID.randomUUID();

        ExecutorService executor = Executors.newFixedThreadPool(2);

        CountDownLatch firstInserted = new CountDownLatch(1);
        CountDownLatch secondAttempting = new CountDownLatch(1);

        try {
            jdbcTemplate.update("""
                    INSERT INTO business_accounts
                        (id, business_name, legal_name, email)
                    VALUES (?, ?, ?, ?)
                    """,
                    businessAccountId,
                    "Concurrency Test Store",
                    "Concurrency Test Store",
                    "concurrency-" + businessAccountId
                            + "@reconcileiq.local"
            );

            Future<String> firstTransaction = executor.submit(() -> {
                try (Connection connection = dataSource.getConnection()) {
                    connection.setAutoCommit(false);

                    try {
                        insertJournalEntry(
                                connection,
                                businessAccountId,
                                "ENTRY-A-" + UUID.randomUUID(),
                                referenceType,
                                referenceId
                        );

                        firstInserted.countDown();

                        if (!secondAttempting.await(
                                TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                            throw new IllegalStateException(
                                    "Second transaction did not start"
                            );
                        }

                        // Give the second transaction time to issue
                        // its competing INSERT before committing.
                        Thread.sleep(200);

                        connection.commit();
                        return "COMMITTED";

                    } catch (Exception exception) {
                        connection.rollback();
                        throw exception;
                    }
                }
            });

            Future<String> secondTransaction = executor.submit(() -> {
                try (Connection connection = dataSource.getConnection()) {
                    connection.setAutoCommit(false);

                    try {
                        if (!firstInserted.await(
                                TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                            throw new IllegalStateException(
                                    "First transaction did not insert"
                            );
                        }

                        secondAttempting.countDown();

                        insertJournalEntry(
                                connection,
                                businessAccountId,
                                "ENTRY-B-" + UUID.randomUUID(),
                                referenceType,
                                referenceId
                        );

                        connection.commit();
                        return "COMMITTED";

                    } catch (SQLException exception) {
                        connection.rollback();
                        return exception.getSQLState();

                    } catch (Exception exception) {
                        connection.rollback();
                        throw exception;
                    }
                }
            });

            String firstResult = firstTransaction.get(
                    TIMEOUT_SECONDS, TimeUnit.SECONDS
            );

            String secondResult = secondTransaction.get(
                    TIMEOUT_SECONDS, TimeUnit.SECONDS
            );

            assertEquals("COMMITTED", firstResult);
            assertEquals("23505", secondResult,
                    "PostgreSQL should reject the duplicate reference");

            Integer count = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*)
                    FROM journal_entries
                    WHERE business_account_id = ?
                      AND reference_type = ?
                      AND reference_id = ?
                    """,
                    Integer.class,
                    businessAccountId,
                    referenceType,
                    referenceId
            );

            assertEquals(1, count,
                    "Only one journal entry should exist for this reference");

        } finally {
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);

            jdbcTemplate.update(
                    "DELETE FROM journal_entries WHERE business_account_id = ?",
                    businessAccountId
            );

            jdbcTemplate.update(
                    "DELETE FROM business_accounts WHERE id = ?",
                    businessAccountId
            );
        }
    }

    private void insertJournalEntry(
            Connection connection,
            UUID businessAccountId,
            String entryNumber,
            String referenceType,
            UUID referenceId
    ) throws SQLException {

        String sql = """
                INSERT INTO journal_entries (
                    business_account_id,
                    entry_number,
                    reference_type,
                    reference_id,
                    description,
                    currency,
                    status
                )
                VALUES (?, ?, ?, ?, ?, 'INR', 'POSTED')
                """;

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setObject(1, businessAccountId);
            statement.setString(2, entryNumber);
            statement.setString(3, referenceType);
            statement.setObject(4, referenceId);
            statement.setString(5, "Concurrency integration test");

            statement.executeUpdate();
        }
    }
}
