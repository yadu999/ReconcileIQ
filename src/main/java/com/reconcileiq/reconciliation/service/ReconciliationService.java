
package com.reconcileiq.reconciliation.service;

import com.reconcileiq.payment.entity.Payment;
import com.reconcileiq.payment.repository.PaymentRepository;
import com.reconcileiq.reconciliation.entity.ReconciliationRun;

import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ReconciliationService {

    private final PaymentRepository paymentRepository;
    private final ReconciliationRunService runService;
    private final ReconciliationPaymentService paymentService;

    public ReconciliationService(
            PaymentRepository paymentRepository,
            ReconciliationRunService runService,
            ReconciliationPaymentService paymentService) {

        this.paymentRepository = paymentRepository;
        this.runService = runService;
        this.paymentService = paymentService;
    }

    public ReconciliationRun reconcileRazorpay(UUID businessAccountId) {

        ReconciliationRun run =
                runService.createRun(businessAccountId);

        UUID runId = run.getId();

        int matched = 0;
        int unmatched = 0;

        List<Payment> payments = List.of();

        Map<String, Integer> exceptionCounts = new HashMap<>();

        try {

            payments =
                    paymentRepository.findByBusinessAccountIdAndStatus(
                            businessAccountId,
                            "CAPTURED"
                    );

            // Initialize total count before processing begins.
            runService.initializeProgress(
                    businessAccountId,
                    runId,
                    payments.size()
            );

            for (Payment payment : payments) {

                String exceptionType = paymentService.processPayment(
                        businessAccountId,
                        payment.getId(),
                        runId
                );

                boolean isMatched = exceptionType == null;

                if (isMatched) {
                    matched++;
                } else {
                    unmatched++;

                    exceptionCounts.merge(
                            exceptionType,
                            1,
                            Integer::sum
                    );
                }

                // Persist progress and heartbeat after payment commits.
                runService.recordProcessedPayment(
                        businessAccountId,
                        runId,
                        isMatched
                );
            }

            return runService.completeRun(
                    businessAccountId,
                    runId,
                    payments.size(),
                    matched,
                    unmatched,
                    exceptionCounts
            );

        } catch (RuntimeException exception) {

            String errorMessage = exception.getMessage();

            if (errorMessage == null || errorMessage.isBlank()) {
                errorMessage = exception.getClass().getSimpleName();
            }

            runService.failRun(
                    businessAccountId,
                    runId,
                    payments.size(),
                    matched,
                    unmatched,
                    errorMessage
            );

            throw exception;
        }
    }
}
