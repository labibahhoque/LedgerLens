package ledgerlens.ledger.dto;

import ledgerlens.ledger.entity.TransactionStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@AllArgsConstructor
public class TransactionResponse {

    private Long id;
    private String transactionReference;
    private String description;
    private TransactionStatus status;
    private LocalDateTime createdAt;
    private List<JournalEntryResponse> journalEntries;
}