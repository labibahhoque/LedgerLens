
package ledgerlens.webhook.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Service
public class WebhookSignatureService {

    private static final String HMAC_SHA256 = "HmacSHA256";

    private final String webhookSecret;

    public WebhookSignatureService(
            @Value("${mock-provider.webhook-secret}") String webhookSecret) {

        if (webhookSecret == null || webhookSecret.isBlank()) {
            throw new IllegalStateException(
                "MOCK_PROVIDER_WEBHOOK_SECRET is not configured"
            );
        }

        this.webhookSecret = webhookSecret;
    }

    // Generate a signature for a raw JSON payload.
    public String generateSignature(String payload) {

        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);

            SecretKeySpec secretKey = new SecretKeySpec(
                webhookSecret.getBytes(StandardCharsets.UTF_8),
                HMAC_SHA256
            );

            mac.init(secretKey);

            byte[] hash = mac.doFinal(
                payload.getBytes(StandardCharsets.UTF_8)
            );

            return "sha256=" + HexFormat.of().formatHex(hash);

        } catch (Exception exception) {
            throw new IllegalStateException(
                "Could not generate webhook signature",
                exception
            );
        }
    }

    // Verify the signature received in the HTTP request.
    public boolean verifySignature(
            String payload,
            String receivedSignature) {

        if (payload == null || receivedSignature == null) {
            return false;
        }

        String normalizedSignature = receivedSignature.trim();

        if (!normalizedSignature.startsWith("sha256=")) {
            return false;
        }

        String receivedHash =
            normalizedSignature.substring("sha256=".length());

        if (!receivedHash.matches("[a-fA-F0-9]{64}")) {
            return false;
        }

        String expectedSignature = generateSignature(payload);

        byte[] expectedBytes = expectedSignature
            .substring("sha256=".length())
            .getBytes(StandardCharsets.US_ASCII);

        byte[] receivedBytes = receivedHash
            .toLowerCase()
            .getBytes(StandardCharsets.US_ASCII);

        return MessageDigest.isEqual(expectedBytes, receivedBytes);
    }
}
