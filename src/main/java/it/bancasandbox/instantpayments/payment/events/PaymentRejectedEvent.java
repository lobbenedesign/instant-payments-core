package it.bancasandbox.instantpayments.payment.events;

import java.time.Instant;

public record PaymentRejectedEvent(
        String endToEndId,
        String reason,
        Instant rejectedAt
) {
}
