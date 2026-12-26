
package ledgerlens.mockprovider.dto;

public record MockWebhookPayload(
        String providerEventId,
        Long paymentId,
        String eventType,
        String providerReference
) {}
