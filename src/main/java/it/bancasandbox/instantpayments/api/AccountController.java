package it.bancasandbox.instantpayments.api;

import it.bancasandbox.instantpayments.domain.Account;
import it.bancasandbox.instantpayments.domain.AccountId;
import it.bancasandbox.instantpayments.domain.AccountOpeningService;
import it.bancasandbox.instantpayments.domain.AccountRepository;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Currency;
import java.util.UUID;

@RestController
@RequestMapping("/accounts")
public class AccountController {

    private final AccountOpeningService accountOpeningService;
    private final AccountRepository accounts;

    public AccountController(AccountOpeningService accountOpeningService, AccountRepository accounts) {
        this.accountOpeningService = accountOpeningService;
        this.accounts = accounts;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountView open(@RequestBody OpenAccountRequest request) {
        AccountId id = accountOpeningService.open(request.iban(), Currency.getInstance(request.currency()));
        Account account = accounts.load(id);
        return AccountView.of(account);
    }

    @GetMapping("/{accountId}")
    public AccountView get(@PathVariable UUID accountId) {
        Account account = accounts.load(new AccountId(accountId));
        return AccountView.of(account);
    }

    public record OpenAccountRequest(@NotBlank String iban, @NotBlank String currency) {
    }

    public record AccountView(String accountId, String balance, String currency, long version) {
        static AccountView of(Account account) {
            return new AccountView(account.id().toString(), account.balance().amount().toPlainString(),
                    account.balance().currency().getCurrencyCode(), account.version());
        }
    }
}
