
package ledgerlens.webhook.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import ledgerlens.mockprovider.dto.MockWebhookPayload;
import ledgerlens.webhook.service.WebhookIngestionService;
import ledgerlens.webhook.service.WebhookSignatureService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/webhooks")
public class WebhookController {

    private final WebhookSignatureService signatureService;
    private final WebhookIngestionService ingestionService;
    private final ObjectMapper objectMapper;

    public WebhookController(
            WebhookSignatureService signatureService,
            WebhookIngestionService ingestionService,
            ObjectMapper objectMapper
    ) {
        this.signatureService = signatureService;
        this.ingestionService = ingestionService;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/provider")
    public ResponseEntity<?> receiveWebhook(
            @RequestBody String rawPayload,
            @RequestHeader(
                    value = "X-Mock-Signature",
                    required = false
            ) String signature
    ) {

        // Step 1: Verify signature.
        if (!signatureService.verifySignature(rawPayload, signature)) {
            return ResponseEntity
                    .status(HttpStatus.UNAUTHORIZED)
                    .body("Invalid webhook signature");
        }

        try {

            // Step 2: Parse payload.
            MockWebhookPayload webhook =
                    objectMapper.readValue(
                            rawPayload,
                            MockWebhookPayload.class
                    );

            // Step 3: Validate required fields.
            if (webhook.providerEventId() == null
                    || webhook.providerEventId().isBlank()
                    || webhook.paymentId() == null
                    || webhook.eventType() == null
                    || webhook.eventType().isBlank()) {

                return ResponseEntity
                        .badRequest()
                        .body("Missing required webhook fields");
            }

            // Step 4: Save webhook and outbox event.
            boolean inserted = ingestionService.receiveWebhook(
                    rawPayload,
                    webhook.providerEventId(),
                    webhook.paymentId(),
                    webhook.eventType()
            );

            if (!inserted) {
                return ResponseEntity.ok(
                        "Duplicate webhook ignored"
                );
            }

            return ResponseEntity.ok(
                    "Webhook received and queued successfully"
            );

        } catch (JsonProcessingException e) {

            return ResponseEntity
                    .badRequest()
                    .body("Invalid webhook JSON payload");

        } catch (Exception e) {

            return ResponseEntity
                    .status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Could not save webhook event");
        }
    }
}
