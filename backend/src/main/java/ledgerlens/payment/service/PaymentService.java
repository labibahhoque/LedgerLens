
package ledgerlens.payment.service;

import ledgerlens.payment.dto.CreatePaymentRequest;
import ledgerlens.payment.dto.PaymentResponse;
import ledgerlens.payment.entity.Payment;
import ledgerlens.payment.provider.MockPaymentProvider;

import org.springframework.stereotype.Service;

@Service
public class PaymentService {

    private final PaymentReservationService reservationService;
    private final PaymentFinalizationService finalizationService;
    private final MockPaymentProvider mockPaymentProvider;

    public PaymentService(
        PaymentReservationService reservationService,
        PaymentFinalizationService finalizationService,
        MockPaymentProvider mockPaymentProvider
    ) {
        this.reservationService = reservationService;
        this.finalizationService = finalizationService;
        this.mockPaymentProvider = mockPaymentProvider;
    }

    public PaymentResponse createPayment(
        Long userId,
        String idempotencyKey,
        CreatePaymentRequest request
    ) {
        PaymentReservationService.Reservation reservation =
            reservationService.reserve(userId, idempotencyKey, request);

        Payment payment = reservation.payment();

        // A retry returns the existing payment without contacting the provider.
        if (!reservation.newlyCreated()) {
            return toResponse(payment);
        }

        finalizationService.markPending(payment.getId());

        MockPaymentProvider.ProviderResult result;

        try {
            result = mockPaymentProvider.processPayment(
                payment.getId(),
                payment.getAmount()
            );
        } catch (Exception exception) {
            // An unexpected provider error is not proof of failure.
            result = new MockPaymentProvider.ProviderResult(
                MockPaymentProvider.ProviderStatus.UNKNOWN,
                null,
                "Provider response could not be confirmed"
            );
        }

        payment = finalizationService.finish(payment.getId(), result);

        return toResponse(payment);
    }

    public PaymentResponse getPayment(Long paymentId, Long userId) {
        // Ownership is checked before returning payment details.
        Payment payment = reservationService.findPayment(paymentId, userId);
        return toResponse(payment);
    }

    private PaymentResponse toResponse(Payment payment) {
        return new PaymentResponse(
            payment.getId(),
            payment.getSourceAccountId(),
            payment.getDestinationAccountId(),
            payment.getAmount(),
            payment.getCurrency(),
            payment.getStatus(),
            payment.getProviderReference(),
            payment.getLedgerTransactionId(),
            payment.getFailureReason(),
            payment.getCreatedAt()
        );
    }
}
