
package ledgerlens.payment.service;

import ledgerlens.account.entity.Account;
import ledgerlens.account.repository.AccountRepository;
import ledgerlens.payment.dto.CreatePaymentRequest;
import ledgerlens.payment.entity.Payment;
import ledgerlens.payment.entity.PaymentStatus;
import ledgerlens.payment.repository.PaymentRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class PaymentReservationService {

    private final PaymentRepository paymentRepository;
    private final AccountRepository accountRepository;

    public PaymentReservationService(
            PaymentRepository paymentRepository,
            AccountRepository accountRepository) {
        this.paymentRepository = paymentRepository;
        this.accountRepository = accountRepository;
    }

    @Transactional
    public Reservation reserve(
            Long userId,
            String idempotencyKey,
            CreatePaymentRequest request) {
        if (userId == null || userId <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid user ID");
        }

        if (idempotencyKey == null || idempotencyKey.isBlank()
                || idempotencyKey.length() > 255) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "A valid Idempotency-Key is required");
        }

        if (request == null || request.sourceAccountId() == null
                || request.destinationAccountId() == null
                || request.amount() == null || request.amount() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid payment details");
        }

        if (request.sourceAccountId().equals(request.destinationAccountId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Source and destination accounts must be different");
        }

        String hash = createRequestHash(request);

        Optional<Payment> existing = paymentRepository.findByUserIdAndIdempotencyKey(
                userId, idempotencyKey);

        if (existing.isPresent()) {
            Payment payment = existing.get();

            if (!payment.getRequestHash().equals(hash)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Idempotency key was already used with different payment details");
            }

            return new Reservation(payment, false);
        }

        Account source = accountRepository
                .findByIdAndUserId(request.sourceAccountId(), userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Source account not found"));

        Account destination = accountRepository
                .findByIdAndUserId(request.destinationAccountId(), userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Destination account not found"));

        if (!source.getCurrency().equals(destination.getCurrency())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Account currencies must match");
        }

        Payment payment = new Payment();
        payment.setUserId(userId);
        payment.setSourceAccountId(source.getId());
        payment.setDestinationAccountId(destination.getId());
        payment.setAmount(request.amount());
        payment.setCurrency(source.getCurrency());
        payment.setIdempotencyKey(idempotencyKey);
        payment.setRequestHash(hash);
        payment.setStatus(PaymentStatus.CREATED);

        try {
            payment = paymentRepository.saveAndFlush(payment);
        } catch (DataIntegrityViolationException exception) {
            // A concurrent request may have reserved this key first.
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A payment with this idempotency key is already being processed");
        }

        return new Reservation(payment, true);
    }

    @Transactional(readOnly = true)
    public Payment findPayment(Long paymentId, Long userId) {
        return paymentRepository.findByIdAndUserId(paymentId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Payment not found"));
    }

    private String createRequestHash(CreatePaymentRequest request) {
        String value = request.sourceAccountId() + "|"
                + request.destinationAccountId() + "|"
                + request.amount();

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(
                    value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    public record Reservation(Payment payment, boolean newlyCreated) {
    }
}
