package it.bancasandbox.instantpayments.domain.persistence;

import it.bancasandbox.instantpayments.domain.AccountId;
import it.bancasandbox.instantpayments.domain.DuplicateTransactionException;
import it.bancasandbox.instantpayments.domain.LedgerEventStore;
import it.bancasandbox.instantpayments.domain.Money;
import it.bancasandbox.instantpayments.domain.event.AccountOpened;
import it.bancasandbox.instantpayments.domain.event.FundsCredited;
import it.bancasandbox.instantpayments.domain.event.FundsDebited;
import it.bancasandbox.instantpayments.domain.event.LedgerEvent;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.List;

@Repository
public class JpaLedgerEventStore implements LedgerEventStore {

    private static final String TYPE_OPENED = "ACCOUNT_OPENED";
    private static final String TYPE_DEBITED = "FUNDS_DEBITED";
    private static final String TYPE_CREDITED = "FUNDS_CREDITED";

    private final LedgerEventJpaRepository repository;

    public JpaLedgerEventStore(LedgerEventJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void append(LedgerEvent event) {
        try {
            repository.save(toEntity(event));
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateTransactionException(event.accountId(), event.transactionId());
        }
    }

    @Override
    public List<LedgerEvent> loadHistory(AccountId accountId) {
        return repository.findByAccountIdOrderBySequenceNumberAsc(accountId.value())
                .stream()
                .map(this::toDomain)
                .toList();
    }

    private LedgerEventEntity toEntity(LedgerEvent event) {
        return switch (event) {
            case AccountOpened opened -> new LedgerEventEntity(
                    opened.eventId(), opened.accountId().value(), TYPE_OPENED,
                    BigDecimal.ZERO, opened.currency().getCurrencyCode(), opened.transactionId(),
                    opened.occurredAt(), opened.sequenceNumber(), opened.iban());
            case FundsDebited debited -> new LedgerEventEntity(
                    debited.eventId(), debited.accountId().value(), TYPE_DEBITED,
                    debited.amount().amount(), debited.amount().currency().getCurrencyCode(),
                    debited.transactionId(), debited.occurredAt(), debited.sequenceNumber(), null);
            case FundsCredited credited -> new LedgerEventEntity(
                    credited.eventId(), credited.accountId().value(), TYPE_CREDITED,
                    credited.amount().amount(), credited.amount().currency().getCurrencyCode(),
                    credited.transactionId(), credited.occurredAt(), credited.sequenceNumber(), null);
        };
    }

    private LedgerEvent toDomain(LedgerEventEntity entity) {
        AccountId accountId = new AccountId(entity.getAccountId());
        Currency currency = Currency.getInstance(entity.getCurrency());
        return switch (entity.getEventType()) {
            case TYPE_OPENED -> new AccountOpened(
                    entity.getEventId(), accountId, entity.getIban(), currency,
                    entity.getTransactionId(), entity.getOccurredAt(), entity.getSequenceNumber());
            case TYPE_DEBITED -> new FundsDebited(
                    entity.getEventId(), accountId, new Money(entity.getAmount(), currency),
                    entity.getTransactionId(), entity.getOccurredAt(), entity.getSequenceNumber());
            case TYPE_CREDITED -> new FundsCredited(
                    entity.getEventId(), accountId, new Money(entity.getAmount(), currency),
                    entity.getTransactionId(), entity.getOccurredAt(), entity.getSequenceNumber());
            default -> throw new IllegalStateException("Tipo evento sconosciuto: " + entity.getEventType());
        };
    }
}
