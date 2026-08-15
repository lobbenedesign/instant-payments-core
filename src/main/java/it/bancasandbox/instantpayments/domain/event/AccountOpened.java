package it.bancasandbox.instantpayments.domain.event;

import it.bancasandbox.instantpayments.domain.AccountId;
import it.bancasandbox.instantpayments.domain.Money;

import java.time.Instant;
import java.util.Currency;
import java.util.UUID;

public record AccountOpened(
        UUID eventId,
        AccountId accountId,
        String iban,
        Currency currency,
        String transactionId,
        Instant occurredAt,
        long sequenceNumber
) implements LedgerEvent {

    @Override
    public Money balanceDelta() {
        return Money.zero(currency);
    }
}
