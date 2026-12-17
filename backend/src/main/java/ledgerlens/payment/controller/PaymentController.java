
package ledgerlens.payment.controller;

import ledgerlens.payment.dto.CreatePaymentRequest;
import ledgerlens.payment.dto.PaymentResponse;
import ledgerlens.payment.service.PaymentService;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse createPayment(
        @RequestHeader("X-User-Id") Long userId,
        @RequestHeader("Idempotency-Key") String idempotencyKey,
        @RequestBody CreatePaymentRequest request
    ) {
        return paymentService.createPayment(
            userId,
            idempotencyKey,
            request
        );
    }

    @GetMapping("/{paymentId}")
    public PaymentResponse getPayment(
        @PathVariable Long paymentId,
        @RequestHeader("X-User-Id") Long userId
    ) {
        return paymentService.getPayment(paymentId, userId);
    }
}
