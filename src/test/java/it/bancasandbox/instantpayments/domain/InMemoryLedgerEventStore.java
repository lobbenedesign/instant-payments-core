package it.bancasandbox.instantpayments.domain;

import it.bancasandbox.instantpayments.domain.event.LedgerEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Fake in-process dell'event store, usato nei test di dominio per evitare la dipendenza
 * da un database reale: la logica testata è quella dell'aggregate, non la persistenza JPA
 * (già coperta separatamente dai test di integrazione sul repository). */
public class InMemoryLedgerEventStore implements LedgerEventStore {

    private final Map<AccountId, List<LedgerEvent>> history = new HashMap<>();

    @Override
    public void append(LedgerEvent event) {
        List<LedgerEvent> events = history.computeIfAbsent(event.accountId(), id -> new ArrayList<>());
        boolean duplicate = events.stream().anyMatch(e ->
                e.transactionId().equals(event.transactionId()) && e.getClass().equals(event.getClass()));
        if (duplicate) {
            throw new DuplicateTransactionException(event.accountId(), event.transactionId());
        }
        events.add(event);
    }

    @Override
    public List<LedgerEvent> loadHistory(AccountId accountId) {
        return List.copyOf(history.getOrDefault(accountId, List.of()));
    }

    public List<LedgerEvent> allEvents() {
        return history.values().stream().flatMap(List::stream).toList();
    }
}
