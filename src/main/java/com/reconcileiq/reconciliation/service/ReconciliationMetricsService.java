
package com.reconcileiq.reconciliation.service;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.concurrent.TimeUnit;

@Service
public class ReconciliationMetricsService {

    private final MeterRegistry meterRegistry;

    public ReconciliationMetricsService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void recordCompleted(
            String runType,
            OffsetDateTime startedAt,
            OffsetDateTime completedAt,
            int totalRecords) {

        recordRun("COMPLETED");

        recordRecords(runType, totalRecords);

        recordDuration(runType, startedAt, completedAt);
    }

    public void recordFailed(String runType) {
        recordRun("FAILED");
    }

    private void recordRun(String status) {
        meterRegistry.counter(
                "reconcileiq.reconciliation.runs",
                "status", status
        ).increment();
    }

    private void recordRecords(String runType, int totalRecords) {
        meterRegistry.counter(
                "reconcileiq.reconciliation.records",
                "run_type", runType
        ).increment(Math.max(0, totalRecords));
    }

    private void recordDuration(
            String runType,
            OffsetDateTime startedAt,
            OffsetDateTime completedAt) {

        if (startedAt == null || completedAt == null) {
            return;
        }

        Duration duration = Duration.between(startedAt, completedAt);

        if (duration.isNegative()) {
            return;
        }

        Timer.builder("reconcileiq.reconciliation.duration")
                .tag("run_type", runType)
                .register(meterRegistry)
                .record(duration);
    }
}
