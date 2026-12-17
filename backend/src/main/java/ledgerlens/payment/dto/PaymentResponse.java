
package ledgerlens.payment.dto;

import ledgerlens.payment.entity.PaymentStatus;
import java.time.LocalDateTime;

public record PaymentResponse(
    Long paymentId,
    Long sourceAccountId,
    Long destinationAccountId,
    Long amount,
    String currency,
    PaymentStatus status,
    String providerReference,
    Long ledgerTransactionId,
    String failureReason,
    LocalDateTime createdAt
) {
}
