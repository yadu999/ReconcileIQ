
package com.reconcileiq.settlement.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.reconcileiq.reconciliation.entity.ReconciliationRun;
import com.reconcileiq.settlement.client.RazorpayRetryExecutor;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.match.MockRestRequestMatchers;
import org.springframework.test.web.client.response.MockRestResponseCreators;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.beans.factory.annotation.Value;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

@SpringBootTest(properties = {
        "razorpay.api.key-id=test_key",
        "razorpay.api.key-secret=test_secret"
})
@Import(RazorpaySettlementReconEndToEndIntegrationTest.MockRazorpayHttpConfig.class)
@Transactional
class RazorpaySettlementReconEndToEndIntegrationTest {

    private static final int PAGE_SIZE = 1000;

    @Autowired
    private RazorpaySettlementReconIngestionService ingestionService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private MockRestServiceServer mockServer;

    @Test
    void shouldImportRazorpayRecordsThroughRealClientAndPersistBothPages()
            throws Exception {

        // 1. Create an isolated business account.
        UUID businessAccountId = UUID.randomUUID();

        jdbcTemplate.update("""
                INSERT INTO business_accounts
                    (id, business_name, legal_name, email)
                VALUES (?, ?, ?, ?)
                """,
                businessAccountId,
                "Razorpay E2E Test Store",
                "Razorpay E2E Test Store",
                "e2e-" + businessAccountId + "@reconcileiq.local"
        );

        // 2. Build a full first page containing 1,000 records.
        List<Map<String, Object>> firstPage = new ArrayList<>();

        for (int i = 0; i < PAGE_SIZE; i++) {
            firstPage.add(createProviderRecord(i));
        }

        // 3. Build the second page containing one additional record.
        List<Map<String, Object>> secondPage = List.of(
                createProviderRecord(PAGE_SIZE)
        );

        String firstResponse = objectMapper.writeValueAsString(
                Map.of(
                        "entity", "collection",
                        "count", PAGE_SIZE,
                        "has_more", true,
                        "items", firstPage
                )
        );

        String secondResponse = objectMapper.writeValueAsString(
                Map.of(
                        "entity", "collection",
                        "count", 1,
                        "has_more", false,
                        "items", secondPage
                )
        );

        // 4. Mock the first actual HTTP request.
        mockServer.expect(
                        ExpectedCount.once(),
                        requestTo(
                                "https://api.razorpay.com/v1/settlements/recon/combined"
                                        + "?year=2026&month=12&count=1000&skip=0"
                        )
                )
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(
                        firstResponse,
                        MediaType.APPLICATION_JSON
                ));

        // 5. Mock the second HTTP request.
        mockServer.expect(
                        ExpectedCount.once(),
                        requestTo(
                                "https://api.razorpay.com/v1/settlements/recon/combined"
                                        + "?year=2026&month=12&count=1000&skip=1000"
                        )
                )
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(
                        secondResponse,
                        MediaType.APPLICATION_JSON
                ));

        // 6. Execute the actual ingestion service.
        // This uses the real RazorpayClient, retry executor,
        // lifecycle service, mapper, page writer and repositories.
        ReconciliationRun completedRun =
                ingestionService.importSettlementRecon(
                        businessAccountId,
                        2026,
                        12,
                        null
                );

        // 7. Verify both HTTP requests were consumed.
        mockServer.verify();

        // 8. Verify reconciliation lifecycle completion.
        assertEquals("COMPLETED", completedRun.getStatus());
        assertEquals(1001, completedRun.getTotalRecords());

        assertEquals(
                1001,
                ((Number) completedRun.getSummary()
                        .get("recordsFetched")).intValue()
        );

        assertEquals(
                2,
                ((Number) completedRun.getSummary()
                        .get("pagesFetched")).intValue()
        );

        // 9. Verify all records reached PostgreSQL.
        Integer storedCount = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM razorpay_settlement_recon_records
                WHERE business_account_id = ?
                """,
                Integer.class,
                businessAccountId
        );

        assertEquals(1001, storedCount);

        // 10. Verify the first record.
        Map<String, Object> firstStored = jdbcTemplate.queryForMap("""
                SELECT
                    entity_id,
                    entity_type,
                    amount_paise,
                    currency,
                    settlement_id,
                    raw_payload ->> 'source_marker' AS source_marker,
                    first_seen_run_id,
                    last_seen_run_id
                FROM razorpay_settlement_recon_records
                WHERE business_account_id = ?
                  AND entity_id = 'pay_e2e_0000'
                """,
                businessAccountId
        );

        assertEquals("pay_e2e_0000", firstStored.get("entity_id"));
        assertEquals("payment", firstStored.get("entity_type"));
        assertEquals(
                100000L,
                ((Number) firstStored.get("amount_paise")).longValue()
        );
        assertEquals("INR", firstStored.get("currency"));
        assertEquals("set_e2e_0000", firstStored.get("settlement_id"));
        assertEquals("razorpay_e2e_fixture", firstStored.get("source_marker"));

        assertEquals(
                completedRun.getId(),
                firstStored.get("first_seen_run_id")
        );

        assertEquals(
                completedRun.getId(),
                firstStored.get("last_seen_run_id")
        );

        // 11. Verify the record from the second page.
        Integer secondPageRecordCount = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM razorpay_settlement_recon_records
                WHERE business_account_id = ?
                  AND entity_id = 'pay_e2e_1000'
                """,
                Integer.class,
                businessAccountId
        );

        assertEquals(1, secondPageRecordCount);
    }

    private Map<String, Object> createProviderRecord(int index) {

        String suffix = String.format("%04d", index);

        Map<String, Object> record = new HashMap<>();

        record.put("entity_id", "pay_e2e_" + suffix);
        record.put("type", "payment");
        record.put("amount", 100000L + index);
        record.put("currency", "INR");
        record.put("payment_id", "pay_e2e_" + suffix);
        record.put("settlement_id", "set_e2e_" + suffix);
        record.put("debit", 100000L + index);
        record.put("credit", 100000L + index);
        record.put("fee", 2000L);
        record.put("tax", 360L);
        record.put("settled", true);
        record.put("on_hold", false);
        record.put("description", "E2E integration test payment");
        record.put("source_marker", "razorpay_e2e_fixture");

        return record;
    }

    @TestConfiguration
    static class MockRazorpayHttpConfig {

        @Bean
        RazorpayMockTransport razorpayMockTransport(
                @Value("${razorpay.api.key-id}") String keyId,
                @Value("${razorpay.api.key-secret}") String keySecret) {

            RestClient.Builder builder = RestClient.builder()
                    .baseUrl("https://api.razorpay.com")
                    .defaultHeaders(headers ->
                            headers.setBasicAuth(keyId, keySecret));

            MockRestServiceServer server =
                    MockRestServiceServer.bindTo(builder).build();

            RestClient client = builder.build();

            return new RazorpayMockTransport(client, server);
        }

        @Bean
        @Primary
        RestClient testRazorpayRestClient(
                RazorpayMockTransport transport) {
            return transport.client();
        }

        @Bean
        MockRestServiceServer mockRestServiceServer(
                RazorpayMockTransport transport) {
            return transport.server();
        }
    }

    record RazorpayMockTransport(
            RestClient client,
            MockRestServiceServer server) {
    }
}
