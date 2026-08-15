package it.bancasandbox.instantpayments.domain;

/** Sollevata quando una transactionId è già stata applicata a questo conto: garantisce
 * che un bonifico non venga mai accreditato o addebitato due volte sullo stesso conto. */
public class DuplicateTransactionException extends RuntimeException {
    public DuplicateTransactionException(AccountId accountId, String transactionId) {
        super("Transazione %s già applicata al conto %s".formatted(transactionId, accountId));
    }
}
