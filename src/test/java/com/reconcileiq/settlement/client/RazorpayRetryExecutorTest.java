
package com.reconcileiq.settlement.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

class RazorpayRetryExecutorTest {

    private RazorpayRetryExecutor createExecutor(
            List<Long> recordedDelays) {

        return new RazorpayRetryExecutor(
                recordedDelays::add,
                () -> 0,
                new SimpleMeterRegistry()
        );
    }

    @Test
    void retriesServerErrorAndEventuallySucceeds() {

        List<Long> delays = new ArrayList<>();
        AtomicInteger attempts = new AtomicInteger();

        RazorpayRetryExecutor executor = createExecutor(delays);

        String result = executor.execute(() -> {

            if (attempts.incrementAndGet() < 3) {
                throw new HttpServerErrorException(
                        HttpStatus.SERVICE_UNAVAILABLE);
            }

            return "success";
        });

        assertEquals("success", result);
        assertEquals(3, attempts.get());
        assertEquals(List.of(500L, 1000L), delays);
    }

    @Test
    void stopsAfterMaximumAttempts() {

        List<Long> delays = new ArrayList<>();
        AtomicInteger attempts = new AtomicInteger();

        RazorpayRetryExecutor executor = createExecutor(delays);

        assertThrows(
                HttpServerErrorException.class,
                () -> executor.execute(() -> {
                    attempts.incrementAndGet();

                    throw new HttpServerErrorException(
                            HttpStatus.INTERNAL_SERVER_ERROR);
                })
        );

        assertEquals(4, attempts.get());
        assertEquals(
                List.of(500L, 1000L, 2000L),
                delays);
    }

    @Test
    void retriesRateLimitResponse() {

        List<Long> delays = new ArrayList<>();
        AtomicInteger attempts = new AtomicInteger();

        RazorpayRetryExecutor executor = createExecutor(delays);

        String result = executor.execute(() -> {

            if (attempts.incrementAndGet() == 1) {
                throw new HttpClientErrorException(
                        HttpStatus.TOO_MANY_REQUESTS);
            }

            return "success";
        });

        assertEquals("success", result);
        assertEquals(2, attempts.get());
        assertEquals(List.of(500L), delays);
    }

    @Test
    void respectsRetryAfterHeader() {

        List<Long> delays = new ArrayList<>();
        AtomicInteger attempts = new AtomicInteger();

        RazorpayRetryExecutor executor = createExecutor(delays);

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.RETRY_AFTER, "3");

        String result = executor.execute(() -> {

            if (attempts.incrementAndGet() == 1) {
                throw new HttpServerErrorException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Service unavailable",
                        headers,
                        new byte[0],
                        StandardCharsets.UTF_8);
            }

            return "success";
        });

        assertEquals("success", result);
        assertEquals(2, attempts.get());
        assertEquals(List.of(3000L), delays);
    }

    @Test
    void capsRetryAfterHeaderAtEightSeconds() {

        List<Long> delays = new ArrayList<>();
        AtomicInteger attempts = new AtomicInteger();

        RazorpayRetryExecutor executor = createExecutor(delays);

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.RETRY_AFTER, "30");

        String result = executor.execute(() -> {

            if (attempts.incrementAndGet() == 1) {
                throw new HttpServerErrorException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Service unavailable",
                        headers,
                        new byte[0],
                        StandardCharsets.UTF_8);
            }

            return "success";
        });

        assertEquals("success", result);
        assertEquals(List.of(8000L), delays);
    }

    @Test
    void retriesResourceAccessException() {

        List<Long> delays = new ArrayList<>();
        AtomicInteger attempts = new AtomicInteger();

        RazorpayRetryExecutor executor = createExecutor(delays);

        String result = executor.execute(() -> {

            if (attempts.incrementAndGet() == 1) {
                throw new ResourceAccessException(
                        "Temporary connection failure");
            }

            return "success";
        });

        assertEquals("success", result);
        assertEquals(2, attempts.get());
        assertEquals(List.of(500L), delays);
    }

    @Test
    void doesNotRetryUnauthorizedResponse() {

        List<Long> delays = new ArrayList<>();
        AtomicInteger attempts = new AtomicInteger();

        RazorpayRetryExecutor executor = createExecutor(delays);

        HttpClientErrorException exception =
                new HttpClientErrorException(HttpStatus.UNAUTHORIZED);

        HttpClientErrorException thrown = assertThrows(
                HttpClientErrorException.class,
                () -> executor.execute(() -> {
                    attempts.incrementAndGet();
                    throw exception;
                })
        );

        assertSame(exception, thrown);
        assertEquals(1, attempts.get());
        assertTrue(delays.isEmpty());
    }

    @Test
    void appliesJitterToBackoff() {

        List<Long> delays = new ArrayList<>();
        AtomicInteger attempts = new AtomicInteger();

        RazorpayRetryExecutor executor =
                new RazorpayRetryExecutor(
                        delays::add,
                        () -> 200,
                        new SimpleMeterRegistry()
                );

        String result = executor.execute(() -> {

            if (attempts.incrementAndGet() < 3) {
                throw new HttpServerErrorException(
                        HttpStatus.SERVICE_UNAVAILABLE);
            }

            return "success";
        });

        assertEquals("success", result);
        assertEquals(List.of(700L, 1200L), delays);
    }

    @Test
    void recordsRetryAndHttpMetrics() {

        List<Long> delays = new ArrayList<>();
        AtomicInteger attempts = new AtomicInteger();

        SimpleMeterRegistry registry = new SimpleMeterRegistry();

        RazorpayRetryExecutor executor =
                new RazorpayRetryExecutor(
                        delays::add,
                        () -> 0,
                        registry
                );

        executor.execute(() -> {

            if (attempts.incrementAndGet() == 1) {
                throw new HttpServerErrorException(
                        HttpStatus.SERVICE_UNAVAILABLE);
            }

            return "success";
        });

        assertEquals(
                1.0,
                registry.counter(
                        "reconcileiq.provider.retries",
                        "provider", "razorpay",
                        "reason", "http",
                        "status", "503"
                ).count()
        );

        assertEquals(
                1.0,
                registry.counter(
                        "reconcileiq.provider.retry.http",
                        "provider", "razorpay"
                ).count()
        );
    }

    @Test
    void recordsExhaustedRetryMetric() {

        SimpleMeterRegistry registry = new SimpleMeterRegistry();

        RazorpayRetryExecutor executor =
                new RazorpayRetryExecutor(
                        milliseconds -> {},
                        () -> 0,
                        registry
                );

        assertThrows(
                HttpServerErrorException.class,
                () -> executor.execute(() -> {
                    throw new HttpServerErrorException(
                            HttpStatus.SERVICE_UNAVAILABLE);
                })
        );

        assertEquals(
                1.0,
                registry.counter(
                        "reconcileiq.provider.retry.exhausted",
                        "provider", "razorpay",
                        "reason", "http",
                        "status", "503"
                ).count()
        );
    }
}
