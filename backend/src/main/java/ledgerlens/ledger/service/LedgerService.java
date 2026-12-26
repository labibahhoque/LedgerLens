package ledgerlens.ledger.service;

import ledgerlens.ledger.dto.*;
import ledgerlens.ledger.entity.*;
import ledgerlens.ledger.repository.*;
import ledgerlens.payment.entity.Payment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class LedgerService {

        private final TransactionRepository transactionRepository;
        private final JournalEntryRepository journalEntryRepository;

        public LedgerService(
                        TransactionRepository transactionRepository,
                        JournalEntryRepository journalEntryRepository) {
                this.transactionRepository = transactionRepository;
                this.journalEntryRepository = journalEntryRepository;
        }

        @Transactional
        public TransactionResponse createTransaction(
                        CreateTransactionRequest request) {

                if (request.getDebitAccountId()
                                .equals(request.getCreditAccountId())) {
                        throw new IllegalArgumentException(
                                        "Debit and credit accounts must be different");
                }

                if (request.getAmount() == null || request.getAmount() <= 0) {
                        throw new IllegalArgumentException(
                                        "Transaction amount must be positive");
                }

                Transaction transaction = new Transaction();

                transaction.setTransactionReference(
                                "TXN-" + UUID.randomUUID());

                transaction.setDescription(request.getDescription());
                transaction.setStatus(TransactionStatus.DRAFT);

                JournalEntry debitEntry = new JournalEntry();

                debitEntry.setAccountId(request.getDebitAccountId());
                debitEntry.setEntryType(EntryType.DEBIT);
                debitEntry.setAmount(request.getAmount());

                transaction.addJournalEntry(debitEntry);

                JournalEntry creditEntry = new JournalEntry();

                creditEntry.setAccountId(request.getCreditAccountId());
                creditEntry.setEntryType(EntryType.CREDIT);
                creditEntry.setAmount(request.getAmount());

                transaction.addJournalEntry(creditEntry);

                validateBalanced(transaction);

                transaction.setStatus(TransactionStatus.POSTED);

                Transaction savedTransaction = transactionRepository.save(transaction);

                return convertToResponse(savedTransaction);
        }

        @Transactional
        public TransactionResponse createPaymentTransaction(Payment payment) {

                if (payment.getSourceAccountId() == null ||
                                payment.getDestinationAccountId() == null) {
                        throw new IllegalArgumentException(
                                        "Payment accounts must be provided");
                }

                if (payment.getAmount() == null || payment.getAmount() <= 0) {
                        throw new IllegalArgumentException(
                                        "Payment amount must be positive");
                }

                if (payment.getSourceAccountId()
                                .equals(payment.getDestinationAccountId())) {
                        throw new IllegalArgumentException(
                                        "Source and destination accounts must be different");
                }

                Transaction transaction = new Transaction();

                transaction.setTransactionReference(
                                "PAY-" + UUID.randomUUID());

                transaction.setDescription(
                                "Ledger posting for payment ID: " + payment.getId());

                transaction.setStatus(TransactionStatus.DRAFT);

              
                JournalEntry debitEntry = new JournalEntry();
                debitEntry.setAccountId(payment.getSourceAccountId());
                debitEntry.setEntryType(EntryType.DEBIT);
                debitEntry.setAmount(payment.getAmount());

                transaction.addJournalEntry(debitEntry);

                
                JournalEntry creditEntry = new JournalEntry();
                creditEntry.setAccountId(payment.getDestinationAccountId());
                creditEntry.setEntryType(EntryType.CREDIT);
                creditEntry.setAmount(payment.getAmount());

                transaction.addJournalEntry(creditEntry);

        
                validateBalanced(transaction);

                transaction.setStatus(TransactionStatus.POSTED);

                Transaction savedTransaction = transactionRepository.save(transaction);

                return convertToResponse(savedTransaction);
        }

        private void validateBalanced(Transaction transaction) {

                long totalDebits = 0;
                long totalCredits = 0;

                for (JournalEntry entry : transaction.getJournalEntries()) {

                        if (entry.getAmount() == null || entry.getAmount() <= 0) {
                                throw new IllegalArgumentException(
                                                "Journal entry amount must be positive");
                        }

                        if (entry.getEntryType() == EntryType.DEBIT) {
                                totalDebits = Math.addExact(
                                                totalDebits, entry.getAmount());
                        } else if (entry.getEntryType() == EntryType.CREDIT) {
                                totalCredits = Math.addExact(
                                                totalCredits, entry.getAmount());
                        }
                }

                if (totalDebits == 0 || totalCredits == 0
                                || totalDebits != totalCredits) {
                        throw new IllegalArgumentException(
                                        "Transaction is not balanced");
                }
        }

        @Transactional(readOnly = true)
        public TransactionResponse getTransaction(Long id) {

                Transaction transaction = transactionRepository.findById(id)
                                .orElseThrow(() -> new RuntimeException(
                                                "Transaction not found: " + id));

                return convertToResponse(transaction);
        }

        @Transactional(readOnly = true)
        public List<TransactionResponse> getTransactionHistory() {

                return transactionRepository
                                .findAllByOrderByCreatedAtDesc()
                                .stream()
                                .map(this::convertToResponse)
                                .toList();
        }

        @Transactional(readOnly = true)
        public List<JournalEntryResponse> getAccountEntries(Long accountId) {

                return journalEntryRepository
                                .findByAccountIdOrderByCreatedAtDesc(accountId)
                                .stream()
                                .map(this::convertJournalEntry)
                                .toList();
        }

        @Transactional
        public TransactionResponse reverseTransaction(Long originalId) {

                Transaction original = transactionRepository.findById(originalId)
                                .orElseThrow(() -> new RuntimeException(
                                                "Original transaction not found"));

                if (original.getStatus() != TransactionStatus.POSTED) {
                        throw new IllegalArgumentException(
                                        "Only posted transactions can be reversed");
                }

                if (transactionRepository.existsByReversalOf_Id(originalId)) {
                        throw new IllegalArgumentException(
                                        "Transaction has already been reversed");
                }

                Transaction reversal = new Transaction();

                reversal.setTransactionReference(
                                "REV-" + UUID.randomUUID());

                reversal.setDescription(
                                "Reversal of " + original.getTransactionReference());

                reversal.setStatus(TransactionStatus.DRAFT);
                reversal.setReversalOf(original);

                for (JournalEntry originalEntry : original.getJournalEntries()) {

                        JournalEntry reversalEntry = new JournalEntry();

                        reversalEntry.setAccountId(originalEntry.getAccountId());

                        reversalEntry.setEntryType(
                                        originalEntry.getEntryType() == EntryType.DEBIT
                                                        ? EntryType.CREDIT
                                                        : EntryType.DEBIT);

                        reversalEntry.setAmount(originalEntry.getAmount());

                        reversal.addJournalEntry(reversalEntry);
                }

                validateBalanced(reversal);

                reversal.setStatus(TransactionStatus.POSTED);

                original.setStatus(TransactionStatus.REVERSED);

                transactionRepository.save(original);

                Transaction savedReversal = transactionRepository.save(reversal);

                return convertToResponse(savedReversal);
        }

        private TransactionResponse convertToResponse(
                        Transaction transaction) {

                List<JournalEntryResponse> entries = transaction.getJournalEntries()
                                .stream()
                                .map(this::convertJournalEntry)
                                .toList();

                return new TransactionResponse(
                                transaction.getId(),
                                transaction.getTransactionReference(),
                                transaction.getDescription(),
                                transaction.getStatus(),
                                transaction.getCreatedAt(),
                                entries);
        }

        private JournalEntryResponse convertJournalEntry(
                        JournalEntry entry) {

                return new JournalEntryResponse(
                                entry.getId(),
                                entry.getAccountId(),
                                entry.getEntryType(),
                                entry.getAmount());
        }
}