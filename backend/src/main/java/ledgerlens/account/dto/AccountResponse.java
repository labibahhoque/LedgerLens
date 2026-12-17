
package ledgerlens.account.dto;

import java.time.LocalDateTime;

public record AccountResponse(
    Long id,
    String accountName,
    String accountType,
    String currency,
    Long balance,
    LocalDateTime createdAt
) {
}
