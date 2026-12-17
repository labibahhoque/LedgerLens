package ledgerlens.ledger.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import ledgerlens.ledger.entity.JournalEntry;

public interface JournalEntryRepository
        extends JpaRepository<JournalEntry, Long> {
    List<JournalEntry> findByTransactionId(Long transactionId);
    List<JournalEntry> findByAccountIdOrderByCreatedAtDesc(Long accountId);
}
