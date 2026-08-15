package it.bancasandbox.instantpayments.domain;

import it.bancasandbox.instantpayments.domain.event.AccountOpened;
import it.bancasandbox.instantpayments.domain.event.LedgerEvent;
import org.springframework.stereotype.Repository;

import java.util.List;

/** Ricostruisce l'aggregate {@link Account} facendo il replay della sua storia di eventi. */
@Repository
public class AccountRepository {

    private final LedgerEventStore eventStore;

    public AccountRepository(LedgerEventStore eventStore) {
        this.eventStore = eventStore;
    }

    public Account load(AccountId accountId) {
        List<LedgerEvent> history = eventStore.loadHistory(accountId);
        if (history.isEmpty()) {
            throw new IllegalStateException("Conto inesistente: " + accountId);
        }
        AccountOpened opened = (AccountOpened) history.get(0);
        return Account.replay(accountId, opened.currency(), history);
    }

    public void append(LedgerEvent event) {
        eventStore.append(event);
    }
}
