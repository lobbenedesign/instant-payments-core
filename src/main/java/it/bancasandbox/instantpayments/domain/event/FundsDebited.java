package it.bancasandbox.instantpayments.domain.event;

import it.bancasandbox.instantpayments.domain.AccountId;
import it.bancasandbox.instantpayments.domain.Money;

import java.time.Instant;
import java.util.UUID;

public record FundsDebited(
        UUID eventId,
        AccountId accountId,
        Money amount,
        String transactionId,
        Instant occurredAt,
        long sequenceNumber
) implements LedgerEvent {

    @Override
    public Money balanceDelta() {
        return new Money(amount.amount().negate(), amount.currency());
    }
}
