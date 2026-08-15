package it.bancasandbox.instantpayments.domain;

import it.bancasandbox.instantpayments.domain.event.FundsCredited;
import it.bancasandbox.instantpayments.domain.event.FundsDebited;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Applica il principio contabile a partita doppia: ogni trasferimento produce esattamente
 * un addebito e un accredito con lo stesso transactionId e lo stesso importo, quindi la
 * somma dei balanceDelta generati da un trasferimento è sempre zero. È l'invariante
 * testato in modo property-based da LedgerInvariantProperties.
 */
@Service
public class LedgerService {

    private final AccountRepository accounts;

    public LedgerService(AccountRepository accounts) {
        this.accounts = accounts;
    }

    @Transactional
    public LedgerTransferResult transfer(AccountId from, AccountId to, Money amount, String transactionId) {
        Instant now = Instant.now();

        Account debtor = accounts.load(from);
        FundsDebited debited = debtor.debit(amount, transactionId, now);
        accounts.append(debited);

        Account creditor = accounts.load(to);
        FundsCredited credited = creditor.credit(amount, transactionId, now);
        accounts.append(credited);

        return new LedgerTransferResult(debited, credited);
    }

    /** Gamba singola: addebita un conto senza contropartita immediata, usata quando la
     * contropartita è un'altra banca e il pareggio contabile avviene in modo asincrono
     * (pacs.008 in uscita, pacs.002 in arrivo). Vedi {@code payment} package per la saga
     * che gestisce l'accredito di compensazione in caso di rifiuto o timeout. */
    @Transactional
    public FundsDebited debitOnly(AccountId accountId, Money amount, String transactionId) {
        Account account = accounts.load(accountId);
        FundsDebited debited = account.debit(amount, transactionId, Instant.now());
        accounts.append(debited);
        return debited;
    }

    @Transactional
    public FundsCredited creditOnly(AccountId accountId, Money amount, String transactionId) {
        Account account = accounts.load(accountId);
        FundsCredited credited = account.credit(amount, transactionId, Instant.now());
        accounts.append(credited);
        return credited;
    }

    public record LedgerTransferResult(FundsDebited debit, FundsCredited credit) {

        /** L'invariante contabile: la somma dei movimenti generati da un trasferimento è zero. */
        public Money netMovement() {
            return debit.balanceDelta().plus(credit.balanceDelta());
        }
    }
}
