package it.bancasandbox.instantpayments.domain;

import it.bancasandbox.instantpayments.domain.event.AccountOpened;
import it.bancasandbox.instantpayments.domain.event.FundsCredited;
import it.bancasandbox.instantpayments.domain.event.FundsDebited;
import it.bancasandbox.instantpayments.domain.event.LedgerEvent;

import java.time.Instant;
import java.util.Currency;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Aggregate event-sourced: nessuno stato persistente proprio, il saldo è sempre la
 * somma dei balanceDelta della storia di eventi. {@link #replay} ricostruisce lo stato
 * corrente; {@link #debit} e {@link #credit} sono operazioni pure che validano le
 * invarianti e restituiscono il prossimo evento, senza mutare la history già scritta.
 */
public final class Account {

    private final AccountId id;
    private final Currency currency;
    private Money balance;
    private long lastSequenceNumber;
    private final Set<String> appliedTransactionIds = new HashSet<>();

    private Account(AccountId id, Currency currency) {
        this.id = id;
        this.currency = currency;
        this.balance = Money.zero(currency);
        this.lastSequenceNumber = 0;
    }

    public static Account replay(AccountId id, Currency currency, List<LedgerEvent> history) {
        Account account = new Account(id, currency);
        for (LedgerEvent event : history) {
            account.apply(event);
        }
        return account;
    }

    private void apply(LedgerEvent event) {
        this.balance = this.balance.plus(event.balanceDelta());
        this.lastSequenceNumber = event.sequenceNumber();
        if (event instanceof FundsDebited || event instanceof FundsCredited) {
            this.appliedTransactionIds.add(event.transactionId());
        }
    }

    public AccountOpened open(String iban, String transactionId, Instant now) {
        return new AccountOpened(UUID.randomUUID(), id, iban, currency, transactionId, now, nextSequence());
    }

    public FundsDebited debit(Money amount, String transactionId, Instant now) {
        requireNotAlreadyApplied(transactionId);
        requirePositive(amount);
        if (!balance.isGreaterThanOrEqual(amount)) {
            throw new InsufficientFundsException(id, amount, balance);
        }
        return new FundsDebited(UUID.randomUUID(), id, amount, transactionId, now, nextSequence());
    }

    public FundsCredited credit(Money amount, String transactionId, Instant now) {
        requireNotAlreadyApplied(transactionId);
        requirePositive(amount);
        return new FundsCredited(UUID.randomUUID(), id, amount, transactionId, now, nextSequence());
    }

    private void requireNotAlreadyApplied(String transactionId) {
        if (appliedTransactionIds.contains(transactionId)) {
            throw new DuplicateTransactionException(id, transactionId);
        }
    }

    private static void requirePositive(Money amount) {
        if (!amount.isPositive()) {
            throw new IllegalArgumentException("L'importo del movimento deve essere positivo: " + amount);
        }
    }

    private long nextSequence() {
        return lastSequenceNumber + 1;
    }

    public AccountId id() {
        return id;
    }

    public Money balance() {
        return balance;
    }

    public long version() {
        return lastSequenceNumber;
    }
}
