package it.bancasandbox.instantpayments.payment.events;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentSettledEvent(
        String endToEndId,
        String debtorAccountId,
        String creditorAccountId,
        BigDecimal amount,
        String currency,
        String vopOutcome,
        Instant settledAt
) {
}
