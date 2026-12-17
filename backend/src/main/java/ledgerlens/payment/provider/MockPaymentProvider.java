
package ledgerlens.payment.provider;

import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class MockPaymentProvider {

    public ProviderResult processPayment(
        Long paymentId,
        Long amount
    ) {
        String reference = "MOCK-" + UUID.randomUUID();

        // Simulate a provider processing a payment.
        if (amount % 10_000 == 0) {
            return new ProviderResult(
                ProviderStatus.SUCCESS,
                reference,
                null
            );
        }

        return new ProviderResult(
            ProviderStatus.FAILED,
            reference,
            "Mock provider declined the payment"
        );
    }

    public enum ProviderStatus {
        SUCCESS,
        FAILED,
        UNKNOWN
    }

    public record ProviderResult(
        ProviderStatus status,
        String reference,
        String failureReason
    ) {
    }
}
