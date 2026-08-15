package it.bancasandbox.instantpayments.iso20022;

import java.math.BigDecimal;
import java.time.LocalDate;

/** FIToFICustomerCreditTransfer — bonifico interbancario, ciò che viaggia fra le due banche. */
public record Pacs008Message(
        String messageId,
        String instructionId,
        String endToEndId,
        String transactionId,
        BigDecimal settlementAmount,
        String currency,
        LocalDate settlementDate,
        String debtorName,
        String debtorIban,
        String debtorAgentBic,
        String creditorAgentBic,
        String creditorName,
        String creditorIban
) {
}
