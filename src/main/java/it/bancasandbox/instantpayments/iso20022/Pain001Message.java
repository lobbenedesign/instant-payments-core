package it.bancasandbox.instantpayments.iso20022;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Customer Credit Transfer Initiation — bonifico iniziato dal cliente verso la sua banca. */
public record Pain001Message(
        String messageId,
        String initiatingPartyName,
        String debtorName,
        String debtorIban,
        String debtorAgentBic,
        LocalDate requestedExecutionDate,
        List<CreditTransferInstruction> instructions
) {
    public record CreditTransferInstruction(
            String endToEndId,
            BigDecimal amount,
            String currency,
            String creditorAgentBic,
            String creditorName,
            String creditorIban,
            String remittanceInformation
    ) {
    }
}
