
package com.reconcileiq.settlement.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.reconcileiq.reconciliation.entity.ReconciliationRun;
import com.reconcileiq.reconciliation.repository.ReconciliationRunRepository;

import com.reconcileiq.settlement.dto.RazorpaySettlementReconItem;
import com.reconcileiq.settlement.entity.RazorpaySettlementReconRecord;
import com.reconcileiq.settlement.repository.RazorpaySettlementReconRecordRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class RazorpaySettlementReconPageWriter {

    private final RazorpaySettlementReconRecordRepository recordRepository;
    private final ReconciliationRunRepository runRepository;
    private final RazorpaySettlementReconRecordMapper mapper;
    private final ObjectMapper objectMapper;

    public RazorpaySettlementReconPageWriter(
            RazorpaySettlementReconRecordRepository recordRepository,
            ReconciliationRunRepository runRepository,
            RazorpaySettlementReconRecordMapper mapper,
            ObjectMapper objectMapper) {

        this.recordRepository = recordRepository;
        this.runRepository = runRepository;
        this.mapper = mapper;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public int writePage(
            UUID businessAccountId,
            UUID runId,
            List<RazorpaySettlementReconItem> items) {

        if (businessAccountId == null || runId == null) {
            throw new IllegalArgumentException(
                    "Business account ID and reconciliation run ID are required");
        }

        if (items == null) {
            throw new IllegalArgumentException(
                    "Reconciliation items cannot be null");
        }

        ReconciliationRun run = runRepository
                .findForUpdate(businessAccountId, runId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Reconciliation run not found"));

        if (!"RUNNING".equals(run.getStatus())) {
            throw new IllegalStateException(
                    "Cannot write records to a run that is not RUNNING");
        }

        for (RazorpaySettlementReconItem item : items) {

            RazorpaySettlementReconRecord record =
                    mapper.toRecord(item, businessAccountId, runId);

            String rawPayloadJson;

            try {
                rawPayloadJson = objectMapper.writeValueAsString(
                        record.getRawPayload());
            } catch (JsonProcessingException exception) {
                throw new IllegalStateException(
                        "Failed to serialize Razorpay reconciliation payload",
                        exception);
            }

            recordRepository.upsert(record, rawPayloadJson);
        }

        int previousTotal = run.getTotalRecords() == null
                ? 0
                : run.getTotalRecords();

        int updatedTotal = Math.addExact(previousTotal, items.size());

        run.setTotalRecords(updatedTotal);

        Map<String, Object> summary = run.getSummary();

        if (summary == null) {
            throw new IllegalStateException(
                    "Reconciliation run summary cannot be null");
        }

        summary.put("recordsFetched", updatedTotal);

        Object previousPages = summary.get("pagesFetched");
        int pageCount = previousPages instanceof Number number
                ? number.intValue()
                : 0;

        summary.put("pagesFetched", Math.addExact(pageCount, 1));
        summary.put("lastPageRecordCount", items.size());
        summary.put("operation", "SETTLEMENT_RECON_IMPORT");

        run.setSummary(summary);
        runRepository.save(run);

        return items.size();
    }
}
