package it.bancasandbox.instantpayments.payment;

import it.bancasandbox.instantpayments.domain.AccountId;
import it.bancasandbox.instantpayments.domain.LedgerService;
import it.bancasandbox.instantpayments.domain.Money;
import it.bancasandbox.instantpayments.payment.events.PaymentReversedEvent;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Currency;

/**
 * Compensazione per pagamenti già regolati localmente ma respinti in modo asincrono dalla
 * banca ricevente (pacs.002 con TxSts=RJCT arrivato dopo il regolamento ottimistico, o
 * mancata risposta entro il timeout budget). Non annulla la transazione originale — ne
 * registra una nuova, di segno opposto, con transactionId derivato "REV-<endToEndId>":
 * il ledger resta append-only e l'intera storia, compensazioni incluse, è ricostruibile
 * dal replay degli eventi. Vedi ADR-004 per il perché di questo pattern invece del 2PC.
 */
@Service
public class PaymentSaga {

    private final PaymentRecordRepository payments;
    private final LedgerService ledgerService;
    private final OutboxWriter outbox;

    public PaymentSaga(PaymentRecordRepository payments, LedgerService ledgerService, OutboxWriter outbox) {
        this.payments = payments;
        this.ledgerService = ledgerService;
        this.outbox = outbox;
    }

    @Transactional
    public PaymentResult compensate(String endToEndId, String reason) {
        PaymentRecordEntity record = payments.findByEndToEndId(endToEndId)
                .orElseThrow(() -> new IllegalArgumentException("Pagamento sconosciuto: " + endToEndId));

        if (record.getStatus() != PaymentStatus.SETTLED) {
            throw new IllegalStateException(
                    "Compensazione possibile solo da stato SETTLED, stato attuale: " + record.getStatus());
        }

        String reversalTransactionId = "REV-" + endToEndId;
        Currency currency = Currency.getInstance(record.getCurrency());
        Money amount = new Money(record.getAmount(), currency);

        ledgerService.transfer(
                new AccountId(record.getCreditorAccountId()),
                new AccountId(record.getDebtorAccountId()),
                amount,
                reversalTransactionId);

        record.transitionTo(PaymentStatus.REVERSED, reason, Instant.now());
        payments.save(record);

        outbox.append(endToEndId, "PaymentReversed",
                new PaymentReversedEvent(endToEndId, reversalTransactionId, reason, Instant.now()));

        return PaymentResult.from(record);
    }
}
