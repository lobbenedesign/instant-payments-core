package it.bancasandbox.instantpayments.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccountTest {

    private final AccountId id = AccountId.newId();

    @Test
    void newAccountHasZeroBalance() {
        Account account = Account.replay(id, Money.EUR, List.of());
        assertThat(account.balance()).isEqualTo(Money.zero(Money.EUR));
    }

    @Test
    void creditIncreasesBalance() {
        Account account = Account.replay(id, Money.EUR, List.of());
        var credited = account.credit(Money.eur("100.00"), "TX-1", Instant.now());
        Account after = Account.replay(id, Money.EUR, List.of(credited));
        assertThat(after.balance()).isEqualTo(Money.eur("100.00"));
    }

    @Test
    void debitFailsWhenFundsAreInsufficient() {
        Account account = Account.replay(id, Money.EUR, List.of());
        assertThatThrownBy(() -> account.debit(Money.eur("10.00"), "TX-1", Instant.now()))
                .isInstanceOf(InsufficientFundsException.class);
    }

    @Test
    void debitSucceedsExactlyAtBalance() {
        Account funded = Account.replay(id, Money.EUR,
                List.of(open(), credit("TX-0", "50.00")));
        var debited = funded.debit(Money.eur("50.00"), "TX-1", Instant.now());
        Account after = Account.replay(id, Money.EUR, List.of(open(), credit("TX-0", "50.00"), debited));
        assertThat(after.balance()).isEqualTo(Money.zero(Money.EUR));
    }

    @Test
    void sameTransactionIdCannotBeAppliedTwiceOnSameAccount() {
        Account account = Account.replay(id, Money.EUR, List.of());
        var credited = account.credit(Money.eur("30.00"), "TX-1", Instant.now());
        Account after = Account.replay(id, Money.EUR, List.of(credited));

        assertThatThrownBy(() -> after.credit(Money.eur("30.00"), "TX-1", Instant.now()))
                .isInstanceOf(DuplicateTransactionException.class);
    }

    @Test
    void debitAndCreditRejectNonPositiveAmounts() {
        Account account = Account.replay(id, Money.EUR, List.of(credit("TX-0", "10.00")));
        assertThatThrownBy(() -> account.debit(Money.zero(Money.EUR), "TX-1", Instant.now()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private it.bancasandbox.instantpayments.domain.event.AccountOpened open() {
        return new it.bancasandbox.instantpayments.domain.event.AccountOpened(
                java.util.UUID.randomUUID(), id, "IT00X0000000000000000000000",
                Money.EUR, "OPEN-1", Instant.now(), 1);
    }

    private it.bancasandbox.instantpayments.domain.event.FundsCredited credit(String txId, String amount) {
        return new it.bancasandbox.instantpayments.domain.event.FundsCredited(
                java.util.UUID.randomUUID(), id, Money.eur(amount), txId, Instant.now(), 2);
    }
}
