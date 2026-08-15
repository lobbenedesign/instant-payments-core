package it.bancasandbox.instantpayments.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Riga di idempotenza e stato del pagamento, chiavata sull'EndToEndId ISO 20022 (già
 * garantito univoco dall'ordinante). Un secondo POST con lo stesso EndToEndId trova questa
 * riga e restituisce l'esito già calcolato invece di rieseguire l'addebito — è la difesa
 * primaria contro il doppio invio; il vincolo unique su (account_id, transaction_id) nel
 * ledger è la seconda linea, indipendente, nel caso l'idempotenza applicativa venga bypassata.
 */
@Entity
@Table(name = "payment_record")
public class PaymentRecordEntity {

    @Id
    @Column(name = "end_to_end_id", length = 64)
    private String endToEndId;

    @Column(name = "debtor_account_id", nullable = false)
    private UUID debtorAccountId;

    @Column(name = "creditor_account_id", nullable = false)
    private UUID creditorAccountId;

    @Column(name = "amount", precision = 19, scale = 4, nullable = false)
    private BigDecimal amount;

    @Column(name = "currency", length = 3, nullable = false)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private PaymentStatus status;

    @Column(name = "vop_outcome", length = 16)
    private String vopOutcome;

    @Column(name = "rejection_reason", length = 256)
    private String rejectionReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    private long version;

    protected PaymentRecordEntity() {
    }

    public PaymentRecordEntity(String endToEndId, UUID debtorAccountId, UUID creditorAccountId,
                                BigDecimal amount, String currency, PaymentStatus status,
                                String vopOutcome, Instant now) {
        this.endToEndId = endToEndId;
        this.debtorAccountId = debtorAccountId;
        this.creditorAccountId = creditorAccountId;
        this.amount = amount;
        this.currency = currency;
        this.status = status;
        this.vopOutcome = vopOutcome;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void transitionTo(PaymentStatus newStatus, String rejectionReason, Instant now) {
        this.status = newStatus;
        this.rejectionReason = rejectionReason;
        this.updatedAt = now;
    }

    public String getEndToEndId() {
        return endToEndId;
    }

    public UUID getDebtorAccountId() {
        return debtorAccountId;
    }

    public UUID getCreditorAccountId() {
        return creditorAccountId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public String getVopOutcome() {
        return vopOutcome;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }
}
