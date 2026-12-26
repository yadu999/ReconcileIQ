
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

        // Create the run in an independently committed transaction.
        ReconciliationRun run =
                runService.createRun(businessAccountId);

        UUID runId = run.getId();

        int matched = 0;
        int unmatched = 0;

        Map<String, Integer> exceptionCounts = new HashMap<>();

        List<Payment> payments =
                paymentRepository.findByBusinessAccountIdAndStatus(
                        businessAccountId,
                        "CAPTURED"
                );

        try {

            for (Payment payment : payments) {

                String exceptionType = paymentService.processPayment(
                        businessAccountId,
                        payment.getId(),
                        runId
                );

                if (exceptionType == null) {
                    matched++;
                } else {
                    unmatched++;
                    exceptionCounts.merge(
                            exceptionType,
                            1,
                            Integer::sum
                    );
                }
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

            // Persist FAILED independently of the failed payment transaction.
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
