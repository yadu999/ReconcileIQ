
package com.reconcileiq.settlement.client;

import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.function.LongSupplier;
import java.util.function.Supplier;


import io.micrometer.core.instrument.MeterRegistry;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.beans.factory.annotation.Autowired;

@Component
public class RazorpayRetryExecutor {

    private static final Logger log =
            LoggerFactory.getLogger(RazorpayRetryExecutor.class);

    private static final String PROVIDER = "razorpay";

    private static final int MAX_ATTEMPTS = 4;

    private static final long INITIAL_BACKOFF_MS = 500;

    private static final long MAX_BACKOFF_MS = 8000;

    private static final long MAX_RETRY_AFTER_MS = 8000;

    private final Sleeper sleeper;
    private final LongSupplier jitterSource;
    private final MeterRegistry meterRegistry;

    @Autowired
    public RazorpayRetryExecutor(MeterRegistry meterRegistry) {
        this(
                Thread::sleep,
                () -> java.util.concurrent.ThreadLocalRandom
                        .current()
                        .nextLong(0, 251),
                meterRegistry
        );
    }

    RazorpayRetryExecutor(
            Sleeper sleeper,
            LongSupplier jitterSource,
            MeterRegistry meterRegistry) {

        this.sleeper = sleeper;
        this.jitterSource = jitterSource;
        this.meterRegistry = meterRegistry;
    }

    public <T> T execute(Supplier<T> operation) {

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {

            try {
                return operation.get();

            } catch (RestClientResponseException exception) {

                int status = exception.getStatusCode().value();

                if (!isRetryableStatus(exception)) {
                    throw exception;
                }

                if (attempt == MAX_ATTEMPTS) {

                    recordExhausted("http", String.valueOf(status));

                    log.error(
                            "Razorpay request failed after {} attempts. "
                                    + "HTTP status: {}.",
                            MAX_ATTEMPTS,
                            status
                    );

                    throw exception;
                }

                recordRetry("http", String.valueOf(status));

                long delay = calculateDelay(attempt, exception);

                log.warn(
                        "Razorpay request encountered retryable HTTP "
                                + "status {}. Attempt {}/{}. Retrying in {} ms.",
                        status,
                        attempt,
                        MAX_ATTEMPTS,
                        delay
                );

                sleep(delay);

            } catch (ResourceAccessException exception) {

                if (attempt == MAX_ATTEMPTS) {

                    recordExhausted("network", "none");

                    log.error(
                            "Razorpay request failed after {} attempts "
                                    + "because of a resource-access failure. "
                                    + "Exception type: {}.",
                            MAX_ATTEMPTS,
                            exception.getClass().getSimpleName()
                    );

                    throw exception;
                }

                recordRetry("network", "none");

                long delay = calculateDelay(attempt, null);

                log.warn(
                        "Razorpay request encountered a resource-access "
                                + "failure. Attempt {}/{}. Retrying in {} ms.",
                        attempt,
                        MAX_ATTEMPTS,
                        delay
                );

                sleep(delay);
            }
        }

        throw new IllegalStateException(
                "Razorpay retry execution ended unexpectedly.");
    }

    private void recordRetry(String reason, String status) {

        meterRegistry.counter(
                "reconcileiq.provider.retries",
                "provider", PROVIDER,
                "reason", reason,
                "status", status
        ).increment();

        String metricName = reason.equals("http")
                ? "reconcileiq.provider.retry.http"
                : "reconcileiq.provider.retry.network";

        meterRegistry.counter(
                metricName,
                "provider", PROVIDER
        ).increment();
    }

    private void recordExhausted(String reason, String status) {

        meterRegistry.counter(
                "reconcileiq.provider.retry.exhausted",
                "provider", PROVIDER,
                "reason", reason,
                "status", status
        ).increment();
    }

    private boolean isRetryableStatus(
            RestClientResponseException exception) {

        int status = exception.getStatusCode().value();

        return status == 429
                || status == 500
                || status == 502
                || status == 503
                || status == 504;
    }

    private long calculateDelay(
            int attempt,
            RestClientResponseException exception) {

        long exponentialDelay = INITIAL_BACKOFF_MS;

        for (int i = 1; i < attempt; i++) {
            exponentialDelay = Math.min(
                    exponentialDelay * 2,
                    MAX_BACKOFF_MS);
        }

        long jitter = Math.max(
                0,
                Math.min(jitterSource.getAsLong(), 250));

        long calculatedDelay = Math.min(
                exponentialDelay + jitter,
                MAX_BACKOFF_MS);

        if (exception == null) {
            return calculatedDelay;
        }

        long retryAfter = getRetryAfterMillis(exception);

        if (retryAfter < 0) {
            return calculatedDelay;
        }

        return Math.min(
                Math.max(calculatedDelay, retryAfter),
                MAX_RETRY_AFTER_MS);
    }

    private long getRetryAfterMillis(
            RestClientResponseException exception) {

        HttpHeaders headers = exception.getResponseHeaders();

        if (headers == null) {
            return -1;
        }

        String retryAfter = headers.getFirst(HttpHeaders.RETRY_AFTER);

        if (retryAfter == null || retryAfter.isBlank()) {
            return -1;
        }

        try {
            long seconds = Long.parseLong(retryAfter.trim());

            if (seconds < 0) {
                return -1;
            }

            return Math.min(
                    Duration.ofSeconds(seconds).toMillis(),
                    MAX_RETRY_AFTER_MS);

        } catch (NumberFormatException ignored) {
            // Retry-After may also contain an HTTP date.
        } catch (ArithmeticException ignored) {
            return MAX_RETRY_AFTER_MS;
        }

        try {
            Instant retryInstant = ZonedDateTime.parse(
                    retryAfter,
                    DateTimeFormatter.RFC_1123_DATE_TIME)
                    .toInstant();

            long delay = Duration.between(
                    Instant.now(),
                    retryInstant).toMillis();

            return Math.max(0, Math.min(
                    delay,
                    MAX_RETRY_AFTER_MS));

        } catch (DateTimeParseException ignored) {
            return -1;
        }
    }

    private void sleep(long delayMillis) {

        try {
            sleeper.sleep(delayMillis);

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Razorpay retry interrupted.",
                    exception);
        }
    }

    @FunctionalInterface
    interface Sleeper {
        void sleep(long milliseconds) throws InterruptedException;
    }
}
