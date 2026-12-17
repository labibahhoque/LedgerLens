
package ledgerlens.payment.dto;

public record CreatePaymentRequest(
    Long sourceAccountId,
    Long destinationAccountId,
    Long amount
) {
}
