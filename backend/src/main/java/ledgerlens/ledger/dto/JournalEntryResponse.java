package ledgerlens.ledger.dto;

import ledgerlens.ledger.entity.EntryType;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class JournalEntryResponse {

    private Long id;
    private Long accountId;
    private EntryType entryType;
    private Long amount;
}