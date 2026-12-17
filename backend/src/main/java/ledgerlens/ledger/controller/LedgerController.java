package ledgerlens.ledger.controller;

import ledgerlens.ledger.dto.*;
import ledgerlens.ledger.service.LedgerService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ledger")
public class LedgerController {

    private final LedgerService ledgerService;

    public LedgerController(LedgerService ledgerService) {
        this.ledgerService = ledgerService;
    }

    @PostMapping("/transactions")
    public ResponseEntity<TransactionResponse> createTransaction(
            @Valid @RequestBody CreateTransactionRequest request
    ) {
        TransactionResponse response =
                ledgerService.createTransaction(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/transactions")
    public ResponseEntity<List<TransactionResponse>> getAllTransactions() {

        return ResponseEntity.ok(
                ledgerService.getTransactionHistory()
        );
    }

    @GetMapping("/transactions/{id}")
    public ResponseEntity<TransactionResponse> getTransaction(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                ledgerService.getTransaction(id)
        );
    }

    @GetMapping("/accounts/{accountId}/entries")
    public ResponseEntity<List<JournalEntryResponse>> getAccountEntries(
            @PathVariable Long accountId
    ) {
        return ResponseEntity.ok(
                ledgerService.getAccountEntries(accountId)
        );
    }

    @PostMapping("/transactions/{id}/reverse")
    public ResponseEntity<TransactionResponse> reverseTransaction(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                ledgerService.reverseTransaction(id)
        );
    }
}