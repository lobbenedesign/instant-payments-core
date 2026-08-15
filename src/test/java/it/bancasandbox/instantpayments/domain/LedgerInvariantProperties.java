package it.bancasandbox.instantpayments.domain;

import it.bancasandbox.instantpayments.domain.event.AccountOpened;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;
import net.jqwik.api.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * L'invariante contabile che deve valere sempre in un ledger a partita doppia: qualunque
 * sequenza di trasferimenti fra due conti lascia invariata la somma dei saldi, e ogni
 * singolo trasferimento produce un net movement di zero (un addebito e un accredito di
 * pari importo). jqwik genera centinaia di sequenze casuali di importi per stressare
 * l'invariante oltre i pochi casi che scriveremmo a mano in un test JUnit tradizionale.
 */
class LedgerInvariantProperties {

    @Property
    void sumOfBalancesIsConservedAcrossAnySequenceOfTransfers(
            @ForAll @Size(min = 1, max = 40) List<@IntRange(min = 1, max = 10_000) Integer> amountsInCents) {

        InMemoryLedgerEventStore store = new InMemoryLedgerEventStore();
        AccountRepository accounts = new AccountRepository(store);
        LedgerService ledger = new LedgerService(accounts);

        AccountId a = AccountId.newId();
        AccountId b = AccountId.newId();

        long total = amountsInCents.stream().mapToLong(Integer::longValue).sum();
        BigDecimal initialFunding = BigDecimal.valueOf(total).movePointLeft(2);

        openAccount(store, a, initialFunding);
        openAccount(store, b, BigDecimal.ZERO);

        int i = 0;
        for (Integer cents : amountsInCents) {
            Money amount = new Money(BigDecimal.valueOf(cents).movePointLeft(2), Money.EUR);
            var result = ledger.transfer(a, b, amount, "TX-" + i++);
            assertThat(result.netMovement()).isEqualTo(Money.zero(Money.EUR));
        }

        Account finalA = accounts.load(a);
        Account finalB = accounts.load(b);
        Money sumOfBalances = finalA.balance().plus(finalB.balance());

        assertThat(sumOfBalances).isEqualTo(new Money(initialFunding, Money.EUR));
        assertThat(finalA.balance()).isEqualTo(Money.zero(Money.EUR));
        assertThat(finalB.balance()).isEqualTo(new Money(initialFunding, Money.EUR));
    }

    private void openAccount(InMemoryLedgerEventStore store, AccountId id, BigDecimal initialCredit) {
        Instant now = Instant.now();
        store.append(new AccountOpened(UUID.randomUUID(), id, "IT00X0000000000000000000000",
                Money.EUR, "OPEN-" + id, now, 1));
        if (initialCredit.signum() > 0) {
            Account account = Account.replay(id, Money.EUR, store.loadHistory(id));
            var credited = account.credit(new Money(initialCredit, Money.EUR), "SEED-" + id, now);
            store.append(credited);
        }
    }
}
