package it.bancasandbox.instantpayments.payment;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentRequest(
        String endToEndId,
        UUID debtorAccountId,
        UUID creditorAccountId,
        BigDecimal amount,
        String currency,
        String declaredCreditorName,
        String actualCreditorAccountHolderName
) {
}
