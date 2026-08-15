package it.bancasandbox.instantpayments.payment.events;

import java.time.Instant;

public record PaymentReversedEvent(
        String endToEndId,
        String reversalTransactionId,
        String reason,
        Instant reversedAt
) {
}
