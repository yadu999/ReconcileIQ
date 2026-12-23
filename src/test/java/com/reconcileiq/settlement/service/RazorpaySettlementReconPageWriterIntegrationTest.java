
package com.reconcileiq.settlement.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.reconcileiq.reconciliation.entity.ReconciliationRun;
import com.reconcileiq.reconciliation.repository.ReconciliationRunRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class RazorpaySettlementReconPageWriterIntegrationTest {

    @Autowired
    private RazorpaySettlementReconPageWriter pageWriter;

    @Autowired
    private ReconciliationRunRepository runRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void shouldInsertAndUpsertProviderRecordWithoutDuplicates()
            throws Exception {

        UUID businessAccountId = UUID.randomUUID();

        jdbcTemplate.update("""
                INSERT INTO business_accounts
                    (id, business_name, legal_name, email)
                VALUES (?, ?, ?, ?)
                """,
                businessAccountId,
                "Integration Test Store",
                "Integration Test Store",
                "test-" + businessAccountId + "@reconcileiq.local"
        );

        UUID firstRunId = createRunningRun(businessAccountId);
        UUID secondRunId = createRunningRun(businessAccountId);

        String firstPayload = """
                {
                    "entity_id": "pay_integration_001",
                    "type": "payment",
                    "amount": 100000,
                    "currency": "INR",
                    "payment_id": "pay_integration_001",
                    "settlement_id": "set_integration_001",
                    "new_provider_field": "original_value"
                }
                """;

        var firstItem = objectMapper.readValue(
                firstPayload,
                com.reconcileiq.settlement.dto.RazorpaySettlementReconItem.class
        );

        assertEquals(
                1,
                pageWriter.writePage(
                        businessAccountId,
                        firstRunId,
                        java.util.List.of(firstItem)
                )
        );

        String updatedPayload = """
                {
                    "entity_id": "pay_integration_001",
                    "type": "payment",
                    "amount": 120000,
                    "currency": "INR",
                    "payment_id": "pay_integration_001",
                    "settlement_id": "set_integration_002",
                    "new_provider_field": "updated_value"
                }
                """;

        var updatedItem = objectMapper.readValue(
                updatedPayload,
                com.reconcileiq.settlement.dto.RazorpaySettlementReconItem.class
        );

        assertEquals(
                1,
                pageWriter.writePage(
                        businessAccountId,
                        secondRunId,
                        java.util.List.of(updatedItem)
                )
        );

        Integer recordCount = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM razorpay_settlement_recon_records
                WHERE business_account_id = ?
                  AND entity_type = 'payment'
                  AND entity_id = 'pay_integration_001'
                """,
                Integer.class,
                businessAccountId
        );

        assertEquals(1, recordCount);

        Map<String, Object> stored = jdbcTemplate.queryForMap("""
                SELECT
                    amount_paise,
                    settlement_id,
                    raw_payload ->> 'new_provider_field'
                        AS provider_field,
                    first_seen_run_id,
                    last_seen_run_id
                FROM razorpay_settlement_recon_records
                WHERE business_account_id = ?
                  AND entity_type = 'payment'
                  AND entity_id = 'pay_integration_001'
                """,
                businessAccountId
        );

        assertEquals(120000L, ((Number) stored.get("amount_paise")).longValue());
        assertEquals("set_integration_002", stored.get("settlement_id"));
        assertEquals("updated_value", stored.get("provider_field"));
        assertEquals(firstRunId, stored.get("first_seen_run_id"));
        assertEquals(secondRunId, stored.get("last_seen_run_id"));
    }

    private UUID createRunningRun(UUID businessAccountId) {

        ReconciliationRun run = new ReconciliationRun();

        run.setBusinessAccountId(businessAccountId);
        run.setRunType("RAZORPAY");
        run.setStatus("RUNNING");
        run.setStartedAt(OffsetDateTime.now(ZoneOffset.UTC));
        run.setTotalRecords(0);
        run.setMatchedRecords(0);
        run.setUnmatchedRecords(0);

        run.setSummary(new java.util.HashMap<>(Map.of(
                "operation", "SETTLEMENT_RECON_IMPORT",
                "recordsFetched", 0,
                "pagesFetched", 0
        )));

        return runRepository.saveAndFlush(run).getId();
    }
}
