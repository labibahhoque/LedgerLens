package ledgerlens.ledger.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.annotation.Generated;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "ledger_transactions")
@Getter
@Setter

public class Transaction {
    @Id
    @GeneratedValue(strategy =GenerationType.IDENTITY)
    private Long id;

    @Column(name="transaction_reference",
        nullable = false,
        unique = true)
    private String transactionReference;
    @Column(nullable = false)
    private String description;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionStatus status;
    @Column(name="created_at", nullable = false)
    private LocalDateTime createdAt;

    @OneToMany(
        mappedBy = "transaction",
        cascade=CascadeType.ALL,
        orphanRemoval = true
    )
    private List<JournalEntry> journalEntries = new ArrayList<>();

    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="reversal_of_id")
    private Transaction reversalOf;

    public void addJournalEntry(JournalEntry journalEntry) {
        journalEntries.add(journalEntry);
        journalEntry.setTransaction(this);
    }
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
