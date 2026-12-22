
package com.reconcileiq.settlement.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RazorpayConfig {

    @Bean
    public RestClient razorpayRestClient(
            @Value("${razorpay.api.key-id}") String keyId,
            @Value("${razorpay.api.key-secret}") String keySecret) {

        if (keyId == null || keyId.isBlank()
                || keySecret == null || keySecret.isBlank()) {
            throw new IllegalStateException(
                    "Razorpay API credentials are not configured.");
        }

        return RestClient.builder()
                .baseUrl("https://api.razorpay.com")
                .defaultHeaders(headers ->
                        headers.setBasicAuth(keyId, keySecret))
                .build();
    }
}
