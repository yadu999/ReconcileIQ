
package com.reconcileiq.settlement.client;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class RazorpayClient {

    private final RestClient razorpayRestClient;

    public RazorpayClient(RestClient razorpayRestClient) {
        this.razorpayRestClient = razorpayRestClient;
    }

    public String fetchSettlements(int count, int skip) {

        if (count < 1 || count > 100) {
            throw new IllegalArgumentException(
                    "Settlement count must be between 1 and 100.");
        }

        if (skip < 0) {
            throw new IllegalArgumentException(
                    "Skip cannot be negative.");
        }

        try {
            return razorpayRestClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/v1/settlements/")
                            .queryParam("count", count)
                            .queryParam("skip", skip)
                            .build())
                    .retrieve()
                    .body(String.class);

        } catch (RestClientException exception) {
            throw new IllegalStateException(
                    "Unable to retrieve settlements from Razorpay. "
                    + "Check API credentials, permissions and connectivity.",
                    exception
            );
        }
    }
}
