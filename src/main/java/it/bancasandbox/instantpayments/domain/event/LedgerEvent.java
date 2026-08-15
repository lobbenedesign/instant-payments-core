package it.bancasandbox.instantpayments.domain.event;

import it.bancasandbox.instantpayments.domain.AccountId;
import it.bancasandbox.instantpayments.domain.Money;

import java.time.Instant;
import java.util.UUID;

/**
 * Fatto immutabile del ledger. Il log di eventi è l'unica fonte di verità: i saldi sono
 * sempre ricostruiti replaying gli eventi, mai aggiornati con un UPDATE distruttivo.
 * Vedi ADR-004 per il ragionamento su outbox vs 2PC che si applica anche qui: append-only
 * per poter fare replay deterministico e audit.
 */
public sealed interface LedgerEvent permits FundsDebited, FundsCredited, AccountOpened {

    UUID eventId();

    AccountId accountId();

    /** Chiave di business del movimento (es. id del pagamento SEPA). Garantisce idempotenza
     * a livello di ledger: lo stesso transactionId non può generare due movimenti dello
     * stesso segno sullo stesso conto. */
    String transactionId();

    Instant occurredAt();

    long sequenceNumber();

    /** Variazione di saldo prodotta da questo evento: positiva per un accredito, negativa
     * per un addebito, zero per eventi che non muovono denaro (es. apertura conto). */
    Money balanceDelta();

    static Money zeroDeltaCurrencyOf(LedgerEvent event) {
        return Money.zero(event.balanceDelta().currency());
    }
}
