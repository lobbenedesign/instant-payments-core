package it.bancasandbox.instantpayments.domain;

public class InsufficientFundsException extends RuntimeException {
    public InsufficientFundsException(AccountId accountId, Money requested, Money available) {
        super("Conto %s: richiesti %s, disponibili %s".formatted(accountId, requested, available));
    }
}
