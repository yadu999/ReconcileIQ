
package com.reconcileiq.settlement.client;

import com.reconcileiq.settlement.dto.RazorpaySettlementCollectionResponse;
import com.reconcileiq.settlement.dto.RazorpaySettlementReconCollectionResponse;

import java.time.YearMonth;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class RazorpayClient {

    private static final long MIN_TIMESTAMP = 946684800L;
    private static final long MAX_TIMESTAMP = 4765046400L;

    private final RestClient razorpayRestClient;
    private final RazorpayRetryExecutor retryExecutor;

    public RazorpayClient(
            RestClient razorpayRestClient,
            RazorpayRetryExecutor retryExecutor) {

        this.razorpayRestClient = razorpayRestClient;
        this.retryExecutor = retryExecutor;
    }

    public RazorpaySettlementCollectionResponse fetchSettlements(
            int count,
            int skip
    ) {
        return fetchSettlements(count, skip, null, null);
    }

    public RazorpaySettlementCollectionResponse fetchSettlements(
            int count,
            int skip,
            Long from,
            Long to
    ) {

        if (count < 1 || count > 100) {
            throw new IllegalArgumentException(
                    "Settlement count must be between 1 and 100."
            );
        }

        if (skip < 0) {
            throw new IllegalArgumentException(
                    "Skip cannot be negative."
            );
        }

        if ((from == null) != (to == null)) {
            throw new IllegalArgumentException(
                    "Both from and to timestamps must be provided together."
            );
        }

        if (from != null) {
            if (from < MIN_TIMESTAMP || from > MAX_TIMESTAMP
                    || to < MIN_TIMESTAMP || to > MAX_TIMESTAMP) {
                throw new IllegalArgumentException(
                        "Settlement timestamps are outside the supported range."
                );
            }

            if (from > to) {
                throw new IllegalArgumentException(
                        "From timestamp cannot be greater than to timestamp."
                );
            }
        }

        RazorpaySettlementCollectionResponse response;

        try {
            response = retryExecutor.execute(() ->
                    razorpayRestClient.get()
                            .uri(uriBuilder -> {
                                uriBuilder
                                        .path("/v1/settlements/")
                                        .queryParam("count", count)
                                        .queryParam("skip", skip);

                                if (from != null) {
                                    uriBuilder
                                            .queryParam("from", from)
                                            .queryParam("to", to);
                                }

                                return uriBuilder.build();
                            })
                            .retrieve()
                            .body(RazorpaySettlementCollectionResponse.class)
            );

        } catch (RestClientException exception) {
            throw new IllegalStateException(
                    "Unable to retrieve settlements from Razorpay. "
                    + "Check API credentials, permissions and connectivity.",
                    exception
            );
        }

        if (response == null) {
            throw new IllegalStateException(
                    "Razorpay returned an empty settlement response."
            );
        }

        if (response.getItems() == null) {
            throw new IllegalStateException(
                    "Razorpay returned a settlement response without items."
            );
        }

        return response;
    }

    public RazorpaySettlementReconCollectionResponse fetchSettlementRecon(
            int year,
            int month,
            Integer day,
            int count,
            int skip
    ) {

        if (year < 2000 || year > 9999) {
            throw new IllegalArgumentException(
                    "Year must be between 2000 and 9999."
            );
        }

        try {
            YearMonth requestedMonth = YearMonth.of(year, month);

            if (day != null
                    && (day < 1 || day > requestedMonth.lengthOfMonth())) {
                throw new IllegalArgumentException(
                        "Day is invalid for the requested month and year."
                );
            }

        } catch (java.time.DateTimeException exception) {
            throw new IllegalArgumentException(
                    "Invalid year or month supplied.",
                    exception
            );
        }

        if (count < 1 || count > 1000) {
            throw new IllegalArgumentException(
                    "Reconciliation count must be between 1 and 1000."
            );
        }

        if (skip < 0) {
            throw new IllegalArgumentException(
                    "Skip cannot be negative."
            );
        }

        RazorpaySettlementReconCollectionResponse response;

        try {
            response = retryExecutor.execute(() ->
                    razorpayRestClient.get()
                            .uri(uriBuilder -> {
                                uriBuilder
                                        .path("/v1/settlements/recon/combined")
                                        .queryParam("year", year)
                                        .queryParam("month", month)
                                        .queryParam("count", count)
                                        .queryParam("skip", skip);

                                if (day != null) {
                                    uriBuilder.queryParam("day", day);
                                }

                                return uriBuilder.build();
                            })
                            .retrieve()
                            .body(
                                    RazorpaySettlementReconCollectionResponse.class
                            )
            );

        } catch (RestClientException exception) {
            throw new IllegalStateException(
                    "Unable to retrieve settlement reconciliation data "
                    + "from Razorpay. Check API credentials, permissions "
                    + "and connectivity.",
                    exception
            );
        }

        if (response == null) {
            throw new IllegalStateException(
                    "Razorpay returned an empty reconciliation response."
            );
        }

        if (response.getItems() == null) {
            throw new IllegalStateException(
                    "Razorpay reconciliation response contains no items collection."
            );
        }

        return response;
    }
}
