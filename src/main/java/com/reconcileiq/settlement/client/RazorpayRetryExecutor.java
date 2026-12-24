
package com.reconcileiq.settlement.client;

import java.time.Duration;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

@Component
public class RazorpayRetryExecutor {

    private static final int MAX_ATTEMPTS = 4;

    private static final long INITIAL_BACKOFF_MS = 500;

    private static final long MAX_BACKOFF_MS = 8000;

    private static final long MAX_RETRY_AFTER_MS = 8000;

    private final Sleeper sleeper;
    private final LongSupplier jitterSource;

    public RazorpayRetryExecutor() {
        this(Thread::sleep, () -> java.util.concurrent.ThreadLocalRandom
                .current()
                .nextLong(0, 251));
    }

    RazorpayRetryExecutor(
            Sleeper sleeper,
            LongSupplier jitterSource) {

        this.sleeper = sleeper;
        this.jitterSource = jitterSource;
    }

    public <T> T execute(Supplier<T> operation) {

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {

            try {
                return operation.get();

            } catch (RestClientResponseException exception) {

                if (!isRetryableStatus(exception)
                        || attempt == MAX_ATTEMPTS) {
                    throw exception;
                }

                long delay = calculateDelay(attempt, exception);

                sleep(delay);

            } catch (ResourceAccessException exception) {

                if (attempt == MAX_ATTEMPTS) {
                    throw exception;
                }

                long delay = calculateDelay(attempt, null);

                sleep(delay);
            }
        }

        throw new IllegalStateException(
                "Razorpay retry execution ended unexpectedly.");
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
