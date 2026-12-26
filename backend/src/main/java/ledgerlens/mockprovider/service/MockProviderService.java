
package ledgerlens.mockprovider.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import ledgerlens.mockprovider.Scenario;
import ledgerlens.mockprovider.dto.MockPaymentRequest;
import ledgerlens.mockprovider.dto.MockProviderResponse;
import ledgerlens.mockprovider.dto.MockWebhookPayload;
import ledgerlens.webhook.service.WebhookSignatureService;

import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class MockProviderService {

    private final WebhookSignatureService signatureService;
    private final ObjectMapper objectMapper;

    public MockProviderService(
            WebhookSignatureService signatureService,
            ObjectMapper objectMapper
    ) {
        this.signatureService = signatureService;
        this.objectMapper = objectMapper;
    }

    public MockProviderResponse processPayment(
            MockPaymentRequest request
    ) {

        String reference = "MOCK-" + UUID.randomUUID();

        String status;
        String message;

        switch (request.scenario()) {

            case SUCCESS -> {
                status = "SUCCESS";
                message = "Payment confirmed by mock provider";
            }

            case FAILURE -> {
                status = "FAILED";
                message = "Payment rejected by mock provider";
            }

            case DELAYED -> {
                try {
                    Thread.sleep(5000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();

                    throw new IllegalStateException(
                            "Payment simulation interrupted", e
                    );
                }

                status = "SUCCESS";
                message = "Delayed payment confirmation";
            }

            case DUPLICATE -> {
                status = "SUCCESS";
                message = "Payment confirmed; duplicate delivery will be simulated later";
            }

            case OUT_OF_ORDER -> {
                status = "SUCCESS";
                message = "Payment confirmed; out-of-order delivery will be simulated later";
            }

            default -> throw new IllegalArgumentException(
                    "Unsupported payment scenario"
            );
        }

        // Generate a unique event ID.
        String eventId = "EVT-" + UUID.randomUUID();

        // Convert payment result into a webhook event.
        MockWebhookPayload webhook = new MockWebhookPayload(
                eventId,
                request.paymentId(),
                "PAYMENT_" + status,
                reference
        );

        try {
            // Serialize the payload into JSON.
            String payloadJson =
                    objectMapper.writeValueAsString(webhook);

            // Sign the exact JSON string.
            String signature =
                    signatureService.generateSignature(payloadJson);

            return new MockProviderResponse(
                    request.paymentId(),
                    reference,
                    status,
                    message,
                    payloadJson,
                    signature
            );

        } catch (JsonProcessingException e) {
            throw new IllegalStateException(
                    "Could not create webhook payload", e
            );
        }
    }
}
