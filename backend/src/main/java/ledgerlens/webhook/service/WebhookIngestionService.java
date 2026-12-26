
package ledgerlens.webhook.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import ledgerlens.outbox.service.OutboxService;
import ledgerlens.webhook.entity.WebhookEvent;
import ledgerlens.webhook.entity.WebhookStatus;
import ledgerlens.webhook.repository.WebhookEventRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WebhookIngestionService {

    private final WebhookEventRepository webhookRepository;
    private final OutboxService outboxService;
    private final ObjectMapper objectMapper;

    public WebhookIngestionService(
            WebhookEventRepository webhookRepository,
            OutboxService outboxService,
            ObjectMapper objectMapper
    ) {
        this.webhookRepository = webhookRepository;
        this.outboxService = outboxService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public boolean receiveWebhook(
            String rawPayload,
            String providerEventId,
            Long paymentId,
            String eventType
    ) throws Exception {

        // 1. Check for duplicate provider events.
        if (webhookRepository.existsByProviderEventId(providerEventId)) {
            return false;
        }

        // 2. Parse the original JSON into a JsonNode.
        JsonNode payload = objectMapper.readTree(rawPayload);

        // 3. Create and save the webhook event.
        WebhookEvent webhook = new WebhookEvent();

        webhook.setProviderEventId(providerEventId);
        webhook.setPaymentId(paymentId);
        webhook.setEventType(eventType);
        webhook.setPayload(payload);
        webhook.setStatus(WebhookStatus.RECEIVED);

        webhookRepository.save(webhook);

        // 4. Create the outbox event in the SAME transaction.
        outboxService.createEvent(
                "WEBHOOK_RECEIVED",
                "PAYMENT",
                paymentId,
                payload
        );

        return true;
    }
}
