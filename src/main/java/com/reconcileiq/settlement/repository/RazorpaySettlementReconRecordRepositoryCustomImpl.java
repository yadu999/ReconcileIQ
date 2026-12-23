
package com.reconcileiq.settlement.repository;

import com.reconcileiq.settlement.entity.RazorpaySettlementReconRecord;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class RazorpaySettlementReconRecordRepositoryCustomImpl
        implements RazorpaySettlementReconRecordRepositoryCustom {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public RazorpaySettlementReconRecordRepositoryCustomImpl(
            NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void upsert(
            RazorpaySettlementReconRecord record,
            String rawPayloadJson) {

        if (record == null) {
            throw new IllegalArgumentException(
                    "Reconciliation record cannot be null.");
        }

        if (rawPayloadJson == null || rawPayloadJson.isBlank()) {
            throw new IllegalArgumentException(
                    "Raw Razorpay payload cannot be empty.");
        }

        if (record.getBusinessAccountId() == null
                || record.getEntityId() == null
                || record.getEntityId().isBlank()
                || record.getEntityType() == null
                || record.getEntityType().isBlank()
                || record.getCurrency() == null
                || record.getFirstSeenRunId() == null
                || record.getLastSeenRunId() == null) {
            throw new IllegalArgumentException(
                    "Required reconciliation record fields are missing.");
        }

        String sql = """
                INSERT INTO razorpay_settlement_recon_records (
                    business_account_id,
                    entity_id,
                    entity_type,
                    payment_id,
                    order_id,
                    settlement_id,
                    settlement_utr,
                    amount_paise,
                    debit_paise,
                    credit_paise,
                    fee_paise,
                    tax_paise,
                    currency,
                    on_hold,
                    settled,
                    description,
                    order_receipt,
                    provider_created_at_epoch,
                    provider_settled_at_epoch,
                    raw_payload,
                    first_seen_run_id,
                    last_seen_run_id
                )
                VALUES (
                    :businessAccountId,
                    :entityId,
                    :entityType,
                    :paymentId,
                    :orderId,
                    :settlementId,
                    :settlementUtr,
                    :amountPaise,
                    :debitPaise,
                    :creditPaise,
                    :feePaise,
                    :taxPaise,
                    :currency,
                    :onHold,
                    :settled,
                    :description,
                    :orderReceipt,
                    :providerCreatedAtEpoch,
                    :providerSettledAtEpoch,
                    CAST(:rawPayload AS jsonb),
                    :firstSeenRunId,
                    :lastSeenRunId
                )
                ON CONFLICT (
                    business_account_id,
                    entity_type,
                    entity_id
                )
                DO UPDATE SET
                    payment_id = EXCLUDED.payment_id,
                    order_id = EXCLUDED.order_id,
                    settlement_id = EXCLUDED.settlement_id,
                    settlement_utr = EXCLUDED.settlement_utr,
                    amount_paise = EXCLUDED.amount_paise,
                    debit_paise = EXCLUDED.debit_paise,
                    credit_paise = EXCLUDED.credit_paise,
                    fee_paise = EXCLUDED.fee_paise,
                    tax_paise = EXCLUDED.tax_paise,
                    currency = EXCLUDED.currency,
                    on_hold = EXCLUDED.on_hold,
                    settled = EXCLUDED.settled,
                    description = EXCLUDED.description,
                    order_receipt = EXCLUDED.order_receipt,
                    provider_created_at_epoch =
                        EXCLUDED.provider_created_at_epoch,
                    provider_settled_at_epoch =
                        EXCLUDED.provider_settled_at_epoch,
                    raw_payload = EXCLUDED.raw_payload,
                    last_seen_run_id = EXCLUDED.last_seen_run_id,
                    last_seen_at = CURRENT_TIMESTAMP
                """;

        MapSqlParameterSource parameters = new MapSqlParameterSource()
                .addValue("businessAccountId", record.getBusinessAccountId())
                .addValue("entityId", record.getEntityId())
                .addValue("entityType", record.getEntityType())
                .addValue("paymentId", record.getPaymentId())
                .addValue("orderId", record.getOrderId())
                .addValue("settlementId", record.getSettlementId())
                .addValue("settlementUtr", record.getSettlementUtr())
                .addValue("amountPaise", record.getAmountPaise())
                .addValue("debitPaise", record.getDebitPaise())
                .addValue("creditPaise", record.getCreditPaise())
                .addValue("feePaise", record.getFeePaise())
                .addValue("taxPaise", record.getTaxPaise())
                .addValue("currency", record.getCurrency())
                .addValue("onHold", record.getOnHold())
                .addValue("settled", record.getSettled())
                .addValue("description", record.getDescription())
                .addValue("orderReceipt", record.getOrderReceipt())
                .addValue(
                        "providerCreatedAtEpoch",
                        record.getProviderCreatedAtEpoch())
                .addValue(
                        "providerSettledAtEpoch",
                        record.getProviderSettledAtEpoch())
                .addValue("rawPayload", rawPayloadJson)
                .addValue("firstSeenRunId", record.getFirstSeenRunId())
                .addValue("lastSeenRunId", record.getLastSeenRunId());

        jdbcTemplate.update(sql, parameters);
    }
}
