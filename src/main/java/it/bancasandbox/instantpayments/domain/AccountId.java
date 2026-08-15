package it.bancasandbox.instantpayments.domain;

import java.util.Objects;
import java.util.UUID;

/** Identità stabile di un conto interno del ledger, distinta dall'IBAN esterno. */
public record AccountId(UUID value) {

    public AccountId {
        Objects.requireNonNull(value, "value");
    }

    public static AccountId newId() {
        return new AccountId(UUID.randomUUID());
    }

    public static AccountId of(String value) {
        return new AccountId(UUID.fromString(value));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
