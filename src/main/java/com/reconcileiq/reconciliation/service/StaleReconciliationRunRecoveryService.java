
package com.reconcileiq.reconciliation.service;

import com.reconcileiq.reconciliation.repository.ReconciliationRunRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Service
public class StaleReconciliationRunRecoveryService {

    private static final Logger log =
            LoggerFactory.getLogger(
                    StaleReconciliationRunRecoveryService.class
            );

    private final ReconciliationRunRepository runRepository;

    @Value("${reconciliation.stale-run-recovery.timeout-minutes:30}")
    private long timeoutMinutes;

    public StaleReconciliationRunRecoveryService(
            ReconciliationRunRepository runRepository) {
        this.runRepository = runRepository;
    }

    @Scheduled(
            fixedDelayString =
                    "${reconciliation.stale-run-recovery.interval-ms:60000}"
    )
    @Transactional
    public void recoverStaleRuns() {

        OffsetDateTime cutoff =
                OffsetDateTime.now().minusMinutes(timeoutMinutes);

        int recoveredCount =
                runRepository.recoverStaleRuns(cutoff);

        if (recoveredCount > 0) {
            log.warn(
                    "Recovered {} stale reconciliation run(s). Cutoff: {}",
                    recoveredCount,
                    cutoff
            );
        } else {
            log.debug("No stale reconciliation runs found.");
        }
    }
}
