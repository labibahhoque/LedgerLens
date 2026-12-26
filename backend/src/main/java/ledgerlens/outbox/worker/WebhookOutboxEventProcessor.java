
package ledgerlens.outbox.worker;

import com.fasterxml.jackson.databind.JsonNode;

import ledgerlens.ledger.dto.TransactionResponse;
import ledgerlens.ledger.service.LedgerService;
import ledgerlens.outbox.entity.OutboxEvent;
import ledgerlens.payment.entity.Payment;
import ledgerlens.payment.entity.PaymentStatus;
import ledgerlens.payment.repository.PaymentRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class WebhookOutboxEventProcessor implements OutboxEventProcessor {

    private static final Logger log =
            LoggerFactory.getLogger(WebhookOutboxEventProcessor.class);

    private final PaymentRepository paymentRepository;
    private final LedgerService ledgerService;

    public WebhookOutboxEventProcessor(
            PaymentRepository paymentRepository,
            LedgerService ledgerService
    ) {
        this.paymentRepository = paymentRepository;
        this.ledgerService = ledgerService;
    }

    @Override
    @Transactional
    public void process(OutboxEvent event) {

        if (!"WEBHOOK_RECEIVED".equals(event.getEventType())) {
            throw new IllegalArgumentException(
                    "Unsupported outbox event type: " + event.getEventType()
            );
        }

        processWebhookReceived(event);
    }

    private void processWebhookReceived(OutboxEvent event) {

        JsonNode payload = event.getPayload();

        if (payload == null) {
            throw new IllegalArgumentException("Webhook payload is missing");
        }

        long paymentId = payload.path("paymentId").asLong(-1);
        String eventType = payload.path("eventType").asText("");
        String providerReference =
                payload.path("providerReference").asText("");

        if (paymentId <= 0 || eventType.isBlank()) {
            throw new IllegalArgumentException("Invalid webhook payload");
        }

        // Lock the payment row while processing this event.
        Payment payment = paymentRepository.findByIdForUpdate(paymentId)
                .orElseThrow(() -> new IllegalStateException(
                        "Payment not found: " + paymentId
                ));

        PaymentStatus currentStatus = payment.getStatus();

        // Do not overwrite a final payment status.
        if (currentStatus == PaymentStatus.SUCCESS ||
                currentStatus == PaymentStatus.FAILED) {

            log.info(
                    "Payment {} already has final status {}. Ignoring webhook.",
                    paymentId,
                    currentStatus
            );

            return;
        }

        switch (eventType) {

            case "PAYMENT_SUCCESS" -> {

                // Create balanced ledger entries.
                TransactionResponse ledgerTransaction =
                        ledgerService.createPaymentTransaction(payment);

                // Link the ledger transaction to the payment.
                payment.setLedgerTransactionId(ledgerTransaction.getId());

                payment.setStatus(PaymentStatus.SUCCESS);
                payment.setProviderReference(providerReference);
                payment.setFailureReason(null);

                paymentRepository.save(payment);

                log.info(
                        "Payment {} successfully posted to ledger transaction {}",
                        paymentId,
                        ledgerTransaction.getId()
                );
            }

            case "PAYMENT_FAILED" -> {

                payment.setStatus(PaymentStatus.FAILED);
                payment.setProviderReference(providerReference);
                payment.setFailureReason(
                        "Payment rejected by mock provider"
                );

                paymentRepository.save(payment);

                log.info("Payment {} marked as FAILED", paymentId);
            }

            default -> throw new IllegalArgumentException(
                    "Unsupported webhook event type: " + eventType
            );
        }
    }
}
