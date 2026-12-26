
package ledgerlens.mockprovider.dto;

public record MockProviderResponse(
        Long paymentId,
        String providerReference,
        String status,
        String message,
        String webhookPayload,
        String signature
) {}
