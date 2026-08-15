package it.bancasandbox.instantpayments.iso20022;

/** FIToFIPaymentStatusReport — esito del pagamento (ACSC/RJCT/...) restituito dalla banca ricevente. */
public record Pacs002Message(
        String messageId,
        String originalInstructionId,
        String originalEndToEndId,
        String originalTransactionId,
        TransactionStatus transactionStatus,
        String reasonCode
) {
    public enum TransactionStatus {
        /** AcceptedSettlementCompleted — regolato con successo. */
        ACSC,
        /** AcceptedTechnicalValidation. */
        ACTC,
        /** Rejected. */
        RJCT,
        /** Pending. */
        PDNG
    }
}
