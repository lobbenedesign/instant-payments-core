package it.bancasandbox.instantpayments.domain.event;

import it.bancasandbox.instantpayments.domain.AccountId;
import it.bancasandbox.instantpayments.domain.Money;

import java.time.Instant;
import java.util.UUID;

public record FundsCredited(
        UUID eventId,
        AccountId accountId,
        Money amount,
        String transactionId,
        Instant occurredAt,
        long sequenceNumber
) implements LedgerEvent {

    @Override
    public Money balanceDelta() {
        return amount;
    }
}
