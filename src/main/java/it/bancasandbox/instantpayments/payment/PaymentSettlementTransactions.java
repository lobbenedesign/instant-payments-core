package it.bancasandbox.instantpayments.payment;

import it.bancasandbox.instantpayments.domain.AccountId;
import it.bancasandbox.instantpayments.domain.LedgerService;
import it.bancasandbox.instantpayments.domain.Money;
import it.bancasandbox.instantpayments.payment.events.PaymentRejectedEvent;
import it.bancasandbox.instantpayments.payment.events.PaymentSettledEvent;
import it.bancasandbox.instantpayments.vop.VopResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Currency;

/**
 * Confini transazionali del pagamento, isolati in un bean separato da PaymentOrchestrator
 * per evitare il classico bug di self-invocation di Spring AOP: se {@code @Transactional}
 * fosse su un metodo della stessa classe chiamato con {@code this.metodo()}, il proxy
 * verrebbe bypassato e la transazione non scatterebbe mai.
 */
@Service
class PaymentSettlementTransactions {

    private final PaymentRecordRepository payments;
    private final LedgerService ledgerService;
    private final OutboxWriter outbox;

    PaymentSettlementTransactions(PaymentRecordRepository payments, LedgerService ledgerService, OutboxWriter outbox) {
        this.payments = payments;
        this.ledgerService = ledgerService;
        this.outbox = outbox;
    }

    @Transactional
    PaymentResult settle(PaymentRequest request, VopResult vop) {
        Currency currency = Currency.getInstance(request.currency());
        Money amount = new Money(request.amount(), currency);

        ledgerService.transfer(
                new AccountId(request.debtorAccountId()),
                new AccountId(request.creditorAccountId()),
                amount,
                request.endToEndId());

        PaymentRecordEntity record = new PaymentRecordEntity(
                request.endToEndId(), request.debtorAccountId(), request.creditorAccountId(),
                request.amount(), request.currency(), PaymentStatus.SETTLED,
                vop.outcome().name(), Instant.now());
        payments.save(record);

        outbox.append(request.endToEndId(), "PaymentSettled", new PaymentSettledEvent(
                request.endToEndId(), request.debtorAccountId().toString(),
                request.creditorAccountId().toString(), request.amount(), request.currency(),
                vop.outcome().name(), Instant.now()));

        return PaymentResult.from(record);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    PaymentResult reject(PaymentRequest request, VopResult vop, String reason) {
        PaymentRecordEntity record = new PaymentRecordEntity(
                request.endToEndId(), request.debtorAccountId(), request.creditorAccountId(),
                request.amount(), request.currency(), PaymentStatus.REJECTED,
                vop.outcome().name(), Instant.now());
        record.transitionTo(PaymentStatus.REJECTED, reason, Instant.now());
        payments.save(record);

        outbox.append(request.endToEndId(), "PaymentRejected",
                new PaymentRejectedEvent(request.endToEndId(), reason, Instant.now()));

        return PaymentResult.from(record);
    }
}
