package it.bancasandbox.instantpayments.domain;

import it.bancasandbox.instantpayments.domain.event.LedgerEvent;

import java.util.List;

/**
 * Log di eventi append-only. Nessun metodo di update o delete esiste di proposito:
 * la sola operazione di scrittura è l'append, la sola lettura è il replay ordinato.
 */
public interface LedgerEventStore {

    void append(LedgerEvent event);

    List<LedgerEvent> loadHistory(AccountId accountId);
}
