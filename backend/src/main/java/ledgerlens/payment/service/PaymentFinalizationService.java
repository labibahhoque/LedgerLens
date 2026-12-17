
package ledgerlens.payment.service;

import ledgerlens.account.entity.Account;
import ledgerlens.account.repository.AccountRepository;
import ledgerlens.ledger.dto.CreateTransactionRequest;
import ledgerlens.ledger.dto.TransactionResponse;
import ledgerlens.ledger.service.LedgerService;
import ledgerlens.payment.entity.Payment;
import ledgerlens.payment.entity.PaymentStatus;
import ledgerlens.payment.provider.MockPaymentProvider;
import ledgerlens.payment.repository.PaymentRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PaymentFinalizationService {

    private final PaymentRepository paymentRepository;
    private final AccountRepository accountRepository;
    private final LedgerService ledgerService;

    public PaymentFinalizationService(
        PaymentRepository paymentRepository,
        AccountRepository accountRepository,
        LedgerService ledgerService
    ) {
        this.paymentRepository = paymentRepository;
        this.accountRepository = accountRepository;
        this.ledgerService = ledgerService;
    }

    @Transactional
    public Payment markPending(Long paymentId) {
        Payment payment = getPayment(paymentId);

        if (payment.getStatus() == PaymentStatus.CREATED) {
            payment.setStatus(PaymentStatus.PENDING);
        }

        return paymentRepository.save(payment);
    }

    @Transactional
    public Payment finish(
        Long paymentId,
        MockPaymentProvider.ProviderResult result
    ) {
        Payment payment = getPayment(paymentId);

        // A repeated provider result must not post the ledger twice.
        if (payment.getStatus() == PaymentStatus.SUCCESS
                || payment.getStatus() == PaymentStatus.FAILED) {
            return payment;
        }

        payment.setProviderReference(result.reference());

        if (result.status() == MockPaymentProvider.ProviderStatus.UNKNOWN) {
            payment.setStatus(PaymentStatus.UNKNOWN);
            payment.setFailureReason("Provider result is not yet known");
            return paymentRepository.save(payment);
        }

        if (result.status() == MockPaymentProvider.ProviderStatus.FAILED) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason(result.failureReason());
            return paymentRepository.save(payment);
        }

        // Lock both accounts in a consistent order.
        Long firstId = Math.min(
            payment.getSourceAccountId(),
            payment.getDestinationAccountId()
        );
        Long secondId = Math.max(
            payment.getSourceAccountId(),
            payment.getDestinationAccountId()
        );

        Account first = lockAccount(firstId, payment.getUserId());
        Account second = lockAccount(secondId, payment.getUserId());

        Account source = first.getId().equals(payment.getSourceAccountId())
            ? first : second;

        Account destination = first.getId().equals(payment.getDestinationAccountId())
            ? first : second;

        if (source.getBalance() < payment.getAmount()) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason("Insufficient account balance");
            return paymentRepository.save(payment);
        }

        long newDestinationBalance;
        try {
            newDestinationBalance = Math.addExact(
                destination.getBalance(), payment.getAmount()
            );
        } catch (ArithmeticException exception) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Destination balance limit exceeded"
            );
        }

        // Reuse the existing double-entry ledger service.
        CreateTransactionRequest transactionRequest =
            new CreateTransactionRequest(
            );

        TransactionResponse transaction =
            ledgerService.createTransaction(transactionRequest);

        // Update balances in the same database transaction as ledger posting.
        source.setBalance(source.getBalance() - payment.getAmount());
        destination.setBalance(newDestinationBalance);

        payment.setLedgerTransactionId(transaction.getId());
        payment.setStatus(PaymentStatus.SUCCESS);
        payment.setFailureReason(null);

        return paymentRepository.save(payment);
    }

    private Payment getPayment(Long paymentId) {
        return paymentRepository.findById(paymentId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Payment not found"
            ));
    }

    private Account lockAccount(Long accountId, Long userId) {
        return accountRepository.findByIdAndUserIdForUpdate(accountId, userId)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Account not found"
            ));
    }
}
