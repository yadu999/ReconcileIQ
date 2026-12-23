
package com.reconcileiq.settlement.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RazorpaySettlementReconItemTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldPreserveKnownAndUnknownRazorpayFields() throws Exception {

        String json = """
                {
                    "entity_id": "pay_test_123",
                    "type": "payment",
                    "amount": 100000,
                    "currency": "INR",
                    "payment_id": "pay_test_123",
                    "settlement_id": "set_test_001",
                    "new_provider_field": "preserved_value",
                    "custom_metadata": {
                        "source": "razorpay",
                        "verified": true
                    }
                }
                """;

        // Deserialize provider JSON.
        RazorpaySettlementReconItem item =
                objectMapper.readValue(
                        json,
                        RazorpaySettlementReconItem.class
                );

        // Verify known fields.
        assertEquals("pay_test_123", item.getEntityId());
        assertEquals("payment", item.getType());
        assertEquals(100000L, item.getAmount());
        assertEquals("INR", item.getCurrency());
        assertEquals("pay_test_123", item.getPaymentId());

        // Verify unknown fields are captured.
        assertEquals(
                "preserved_value",
                item.getAdditionalProperties().get("new_provider_field")
        );

        assertNotNull(
                item.getAdditionalProperties().get("custom_metadata")
        );

        // Serialize back to JSON.
        String serialized = objectMapper.writeValueAsString(item);

        JsonNode result = objectMapper.readTree(serialized);

        // Verify unknown fields survive serialization.
        assertEquals(
                "preserved_value",
                result.get("new_provider_field").asText()
        );

        assertEquals(
                "razorpay",
                result.get("custom_metadata").get("source").asText()
        );

        assertTrue(
                result.get("custom_metadata").get("verified").asBoolean()
        );
    }
}
