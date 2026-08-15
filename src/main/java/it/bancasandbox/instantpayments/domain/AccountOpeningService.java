package it.bancasandbox.instantpayments.domain;

import it.bancasandbox.instantpayments.domain.event.AccountOpened;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Currency;
import java.util.UUID;

@Service
public class AccountOpeningService {

    private final AccountRepository accounts;

    public AccountOpeningService(AccountRepository accounts) {
        this.accounts = accounts;
    }

    @Transactional
    public AccountId open(String iban, Currency currency) {
        AccountId id = AccountId.newId();
        Account account = Account.replay(id, currency, java.util.List.of());
        AccountOpened opened = account.open(iban, "OPEN-" + UUID.randomUUID(), Instant.now());
        accounts.append(opened);
        return id;
    }
}
