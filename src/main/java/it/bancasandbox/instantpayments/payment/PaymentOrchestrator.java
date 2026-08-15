package it.bancasandbox.instantpayments.payment;

import it.bancasandbox.instantpayments.domain.InsufficientFundsException;
import it.bancasandbox.instantpayments.vop.VopEngine;
import it.bancasandbox.instantpayments.vop.VopOutcome;
import it.bancasandbox.instantpayments.vop.VopResult;
import org.springframework.stereotype.Service;

/**
 * Orchestra un pagamento SEPA Instant end-to-end: idempotenza sull'EndToEndId, VoP prima di
 * muovere denaro, regolamento sul ledger, evento outbox. Il "regolamento" qui è ottimistico
 * (avviene entro il budget di 10s dell'IPR appena il VoP passa); l'eventuale rifiuto tardivo
 * della banca ricevente arriva in modo asincrono ed è gestito da {@link PaymentSaga} con una
 * transazione di compensazione, non annullando quella originale.
 */
@Service
public class PaymentOrchestrator {

    private final PaymentRecordRepository payments;
    private final VopEngine vopEngine;
    private final PaymentSettlementTransactions transactions;

    public PaymentOrchestrator(PaymentRecordRepository payments, VopEngine vopEngine,
                                PaymentSettlementTransactions transactions) {
        this.payments = payments;
        this.vopEngine = vopEngine;
        this.transactions = transactions;
    }

    public PaymentResult initiate(PaymentRequest request) {
        return payments.findByEndToEndId(request.endToEndId())
                .map(PaymentResult::from)
                .orElseGet(() -> execute(request));
    }

    private PaymentResult execute(PaymentRequest request) {
        VopResult vop = vopEngine.match(request.declaredCreditorName(), request.actualCreditorAccountHolderName());

        if (vop.outcome() == VopOutcome.NO_MATCH) {
            return transactions.reject(request, vop,
                    "VoP NO_MATCH: nome beneficiario dichiarato non corrisponde all'intestatario dell'IBAN");
        }

        try {
            return transactions.settle(request, vop);
        } catch (InsufficientFundsException e) {
            return transactions.reject(request, vop, e.getMessage());
        }
    }
}
