
package com.reconcileiq.settlement.client;

import com.reconcileiq.settlement.dto.RazorpaySettlementCollectionResponse;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class RazorpayClient {

    private static final long MIN_TIMESTAMP = 946684800L;
    private static final long MAX_TIMESTAMP = 4765046400L;

    private final RestClient razorpayRestClient;

    public RazorpayClient(RestClient razorpayRestClient) {
        this.razorpayRestClient = razorpayRestClient;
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

        try {
            RazorpaySettlementCollectionResponse response =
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
                            .body(RazorpaySettlementCollectionResponse.class);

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

        } catch (RestClientException exception) {
            throw new IllegalStateException(
                    "Unable to retrieve settlements from Razorpay. "
                    + "Check API credentials, permissions and connectivity.",
                    exception
            );
        }
    }
}
