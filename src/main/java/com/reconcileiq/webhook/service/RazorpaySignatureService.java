
package com.reconcileiq.webhook.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Service
public class RazorpaySignatureService {

    @Value("${razorpay.webhook.secret:}")
    private String webhookSecret;

    public boolean verifySignature(String payload, String signature) {

        if (payload == null || signature == null || signature.isBlank()) {
            return false;
        }

        if (webhookSecret == null || webhookSecret.isBlank()) {
            throw new IllegalStateException(
                "Razorpay webhook secret is not configured"
            );
        }

        try {
            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec secretKey = new SecretKeySpec(
                webhookSecret.getBytes(StandardCharsets.UTF_8),
                "HmacSHA256"
            );

            mac.init(secretKey);

            byte[] expectedSignature = mac.doFinal(
                payload.getBytes(StandardCharsets.UTF_8)
            );

            byte[] receivedSignature = HexFormat.of().parseHex(signature);

            return MessageDigest.isEqual(
                expectedSignature,
                receivedSignature
            );

        } catch (IllegalArgumentException e) {
            return false;
        } catch (Exception e) {
            throw new IllegalStateException(
                "Unable to verify Razorpay webhook signature", e
            );
        }
    }
}
