
package ledgerlens.account.controller;

import ledgerlens.account.dto.AccountResponse;
import ledgerlens.account.entity.Account;
import ledgerlens.account.repository.AccountRepository;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountRepository accountRepository;

    public AccountController(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @GetMapping
    public List<AccountResponse> getAccounts(
        @RequestHeader("X-User-Id") Long userId
    ) {
        return accountRepository
            .findAllByUserIdOrderByCreatedAtDesc(userId)
            .stream()
            .map(this::toResponse)
            .toList();
    }

    private AccountResponse toResponse(Account account) {
        return new AccountResponse(
            account.getId(),
            account.getAccountName(),
            account.getAccountType(),
            account.getCurrency(),
            account.getBalance(),
            account.getCreatedAt()
        );
    }
}
