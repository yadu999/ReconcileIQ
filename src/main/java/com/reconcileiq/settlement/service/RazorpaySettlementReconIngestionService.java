package com.reconcileiq.settlement.service;

import com.reconcileiq.reconciliation.entity.ReconciliationRun;
import com.reconcileiq.reconciliation.service.ReconciliationRunLifecycleService;
import com.reconcileiq.settlement.client.RazorpayClient;
import com.reconcileiq.settlement.dto.RazorpaySettlementReconCollectionResponse;
import com.reconcileiq.settlement.dto.RazorpaySettlementReconItem;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class RazorpaySettlementReconIngestionService {

    private static final int PAGE_SIZE = 1000;

    private final RazorpayClient razorpayClient;
    private final RazorpaySettlementReconPageWriter pageWriter;
    private final ReconciliationRunLifecycleService lifecycleService;

    public RazorpaySettlementReconIngestionService(
            RazorpayClient razorpayClient,
            RazorpaySettlementReconPageWriter pageWriter,
            ReconciliationRunLifecycleService lifecycleService) {

        this.razorpayClient = razorpayClient;
        this.pageWriter = pageWriter;
        this.lifecycleService = lifecycleService;
    }

    public ReconciliationRun importSettlementRecon(
            UUID businessAccountId,
            int year,
            int month,
            Integer day) {

        ReconciliationRun run =
                lifecycleService.startSettlementReconImport(
                        businessAccountId, year, month, day);

        try {
            int skip = 0;

            while (true) {

                RazorpaySettlementReconCollectionResponse response =
                        razorpayClient.fetchSettlementRecon(
                                year, month, day, PAGE_SIZE, skip);

                validateResponse(response);

                List<RazorpaySettlementReconItem> items =
                        response.getItems();

                if (items.size() > PAGE_SIZE) {
                    throw new IllegalStateException(
                            "Razorpay returned more records than requested.");
                }

                if (items.stream().anyMatch(item -> item == null)) {
                    throw new IllegalStateException(
                            "Razorpay returned a page containing a null record.");
                }

                Boolean hasMore = response.getHasMore();

                if (items.isEmpty()) {

                    if (Boolean.TRUE.equals(hasMore)) {
                        throw new IllegalStateException(
                                "Razorpay indicates more records exist "
                                + "but returned an empty page.");
                    }

                    break;
                }

                pageWriter.writePage(
                        businessAccountId, run.getId(), items);

                if (Boolean.FALSE.equals(hasMore)) {
                    break;
                }

                if (items.size() < PAGE_SIZE) {

                    if (Boolean.TRUE.equals(hasMore)) {
                        throw new IllegalStateException(
                                "Razorpay indicates more records exist, "
                                + "but returned a short page. "
                                + "Stopping to prevent incomplete import.");
                    }

                    break;
                }

                skip = Math.addExact(skip, items.size());
            }

            return lifecycleService.completeImport(
                    businessAccountId, run.getId());

        } catch (Exception exception) {

            try {
                lifecycleService.failImport(
                        businessAccountId, run.getId(), exception);
            } catch (Exception failureException) {
                exception.addSuppressed(failureException);
            }

            throw new IllegalStateException(
                    "Razorpay settlement reconciliation import failed. "
                    + "Run ID: " + run.getId(),
                    exception);
        }
    }

    private void validateResponse(
            RazorpaySettlementReconCollectionResponse response) {

        if (response == null) {
            throw new IllegalStateException(
                    "Razorpay returned a null settlement reconciliation response.");
        }

        if (response.getItems() == null) {
            throw new IllegalStateException(
                    "Razorpay response is missing the items collection.");
        }

        if (response.getCount() == null) {
            throw new IllegalStateException(
                    "Razorpay response is missing the count field.");
        }

        if (response.getCount() < 0) {
            throw new IllegalStateException(
                    "Razorpay returned a negative record count.");
        }

        if (response.getCount() != response.getItems().size()) {
            throw new IllegalStateException(
                    "Razorpay response count does not match "
                    + "the number of returned items.");
        }

        String entity = response.getEntity();

        if (entity != null && !"collection".equals(entity)) {
            throw new IllegalStateException(
                    "Razorpay returned an unexpected response entity: "
                    + entity);
        }
    }
}