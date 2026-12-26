
package com.reconcileiq.reconciliation.service;

import com.reconcileiq.reconciliation.entity.ReconciliationRun;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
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
class ReconciliationConcurrencyIntegrationTest {

    @Autowired
    private ReconciliationService reconciliationService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldCreateOnlyOneAllocationAndJournalEntryForConcurrentReconciliation()
            throws Exception {

        UUID businessAccountId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();

        String razorpayOrderId = "order_" + UUID.randomUUID();

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            createFixture(
                    businessAccountId,
                    customerId,
                    orderId,
                    paymentId,
                    razorpayOrderId
            );

            CountDownLatch ready = new CountDownLatch(2);
            CountDownLatch start = new CountDownLatch(1);

            Future<ReconciliationRun> first = executor.submit(() -> {
                ready.countDown();
                start.await();

                return reconciliationService.reconcileRazorpay(
                        businessAccountId
                );
            });

            Future<ReconciliationRun> second = executor.submit(() -> {
                ready.countDown();
                start.await();

                return reconciliationService.reconcileRazorpay(
                        businessAccountId
                );
            });

            assertTrue(
                    ready.await(10, TimeUnit.SECONDS),
                    "Both workers should become ready"
            );

            // Release both reconciliation requests together.
            start.countDown();

            ReconciliationRun firstRun =
                    first.get(30, TimeUnit.SECONDS);

            ReconciliationRun secondRun =
                    second.get(30, TimeUnit.SECONDS);

            assertEquals("COMPLETED", firstRun.getStatus());
            assertEquals("COMPLETED", secondRun.getStatus());

            assertNotEquals(firstRun.getId(), secondRun.getId());

            // Exactly one allocation must exist.
            Integer allocationCount = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*)
                    FROM payment_allocations
                    WHERE business_account_id = ?
                      AND payment_id = ?
                    """,
                    Integer.class,
                    businessAccountId,
                    paymentId
            );

            assertEquals(1, allocationCount);

            // Exactly one payment journal entry must exist.
            Integer journalEntryCount = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*)
                    FROM journal_entries
                    WHERE business_account_id = ?
                      AND reference_type = 'PAYMENT'
                      AND reference_id = ?
                    """,
                    Integer.class,
                    businessAccountId,
                    paymentId
            );

            assertEquals(1, journalEntryCount);

            // A payment journal entry must contain two lines.
            Integer journalLineCount = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*)
                    FROM journal_lines jl
                    JOIN journal_entries je
                      ON je.business_account_id = jl.business_account_id
                     AND je.id = jl.journal_entry_id
                    WHERE je.business_account_id = ?
                      AND je.reference_type = 'PAYMENT'
                      AND je.reference_id = ?
                    """,
                    Integer.class,
                    businessAccountId,
                    paymentId
            );

            assertEquals(2, journalLineCount);

            // Both reconciliation requests must have completed.
            Integer completedRunCount = jdbcTemplate.queryForObject("""
                    SELECT COUNT(*)
                    FROM reconciliation_runs
                    WHERE business_account_id = ?
                      AND status = 'COMPLETED'
                    """,
                    Integer.class,
                    businessAccountId
            );

            assertEquals(2, completedRunCount);

            // The order must be fully paid.
            String orderStatus = jdbcTemplate.queryForObject("""
                    SELECT status
                    FROM orders
                    WHERE business_account_id = ?
                      AND id = ?
                    """,
                    String.class,
                    businessAccountId,
                    orderId
            );

            assertEquals("PAID", orderStatus);

        } finally {
            executor.shutdownNow();
            executor.awaitTermination(10, TimeUnit.SECONDS);

            cleanupFixture(
                    businessAccountId,
                    customerId,
                    orderId,
                    paymentId
            );
        }
    }

    private void createFixture(
            UUID businessAccountId,
            UUID customerId,
            UUID orderId,
            UUID paymentId,
            String razorpayOrderId) {

        jdbcTemplate.update("""
                INSERT INTO business_accounts
                    (id, business_name, legal_name, email)
                VALUES (?, ?, ?, ?)
                """,
                businessAccountId,
                "Concurrency Test Store",
                "Concurrency Test Store",
                "concurrency-" + businessAccountId + "@test.local"
        );

        jdbcTemplate.update("""
                INSERT INTO customers
                    (id, business_account_id, name)
                VALUES (?, ?, ?)
                """,
                customerId,
                businessAccountId,
                "Concurrency Test Customer"
        );

        jdbcTemplate.update("""
                INSERT INTO orders
                    (id, business_account_id, customer_id,
                     order_number, total_amount, currency,
                     status, razorpay_order_id)
                VALUES (?, ?, ?, ?, ?, 'INR', 'PENDING', ?)
                """,
                orderId,
                businessAccountId,
                customerId,
                "ORD-" + orderId,
                new BigDecimal("500.00"),
                razorpayOrderId
        );

        jdbcTemplate.update("""
                INSERT INTO payments
                    (id, business_account_id, customer_id,
                     razorpay_order_id, razorpay_payment_id,
                     amount, currency, status)
                VALUES (?, ?, ?, ?, ?, ?, 'INR', 'CAPTURED')
                """,
                paymentId,
                businessAccountId,
                customerId,
                razorpayOrderId,
                "pay_" + paymentId,
                new BigDecimal("500.00")
        );

        jdbcTemplate.update("""
                INSERT INTO ledger_accounts
                    (business_account_id, account_code,
                     account_name, account_type, currency)
                VALUES
                    (?, '1010', 'Razorpay Clearing', 'ASSET', 'INR'),
                    (?, '4000', 'Sales Revenue', 'REVENUE', 'INR')
                """,
                businessAccountId,
                businessAccountId
        );
    }

    private void cleanupFixture(
            UUID businessAccountId,
            UUID customerId,
            UUID orderId,
            UUID paymentId) {

        jdbcTemplate.update("""
                DELETE FROM journal_lines
                WHERE business_account_id = ?
                """, businessAccountId);

        jdbcTemplate.update("""
                DELETE FROM journal_entries
                WHERE business_account_id = ?
                """, businessAccountId);

        jdbcTemplate.update("""
                DELETE FROM payment_allocations
                WHERE business_account_id = ?
                """, businessAccountId);

        jdbcTemplate.update("""
                DELETE FROM reconciliation_exceptions
                WHERE business_account_id = ?
                """, businessAccountId);

        jdbcTemplate.update("""
                DELETE FROM reconciliation_runs
                WHERE business_account_id = ?
                """, businessAccountId);

        jdbcTemplate.update("""
                DELETE FROM payments
                WHERE business_account_id = ?
                """, businessAccountId);

        jdbcTemplate.update("""
                DELETE FROM orders
                WHERE business_account_id = ?
                """, businessAccountId);

        jdbcTemplate.update("""
                DELETE FROM ledger_accounts
                WHERE business_account_id = ?
                """, businessAccountId);

        jdbcTemplate.update("""
                DELETE FROM customers
                WHERE business_account_id = ?
                """, businessAccountId);

        jdbcTemplate.update("""
                DELETE FROM business_accounts
                WHERE id = ?
                """, businessAccountId);
    }
}
