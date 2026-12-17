package ledgerlens.ledger.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateTransactionRequest {

    @NotNull
    private Long debitAccountId;

    @NotNull
    private Long creditAccountId;

    @NotNull
    @Positive
    private Long amount;

    @NotBlank
    private String description;
}