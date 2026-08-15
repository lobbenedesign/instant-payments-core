package it.bancasandbox.instantpayments.domain.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Riga append-only del ledger. Il vincolo (account_id, sequence_number) protegge
 * dalla scrittura concorrente sullo stesso conto; (account_id, transaction_id, event_type)
 * protegge dal doppio invio dello stesso movimento (idempotenza a livello di storage,
 * seconda linea di difesa oltre al controllo applicativo in Account).
 */
@Entity
@Table(
        name = "ledger_event",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_ledger_event_seq", columnNames = {"account_id", "sequence_number"}),
                @UniqueConstraint(name = "uq_ledger_event_txn", columnNames = {"account_id", "transaction_id", "event_type"})
        }
)
public class LedgerEventEntity {

    @Id
    @Column(name = "event_id")
    private UUID eventId;

    @Column(name = "account_id", nullable = false)
    private UUID accountId;

    @Column(name = "event_type", nullable = false, length = 32)
    private String eventType;

    @Column(name = "amount", precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(name = "currency", length = 3)
    private String currency;

    @Column(name = "transaction_id", nullable = false, length = 64)
    private String transactionId;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "sequence_number", nullable = false)
    private long sequenceNumber;

    @Column(name = "iban", length = 34)
    private String iban;

    protected LedgerEventEntity() {
        // richiesto da JPA
    }

    public LedgerEventEntity(UUID eventId, UUID accountId, String eventType, BigDecimal amount,
                              String currency, String transactionId, Instant occurredAt,
                              long sequenceNumber, String iban) {
        this.eventId = eventId;
        this.accountId = accountId;
        this.eventType = eventType;
        this.amount = amount;
        this.currency = currency;
        this.transactionId = transactionId;
        this.occurredAt = occurredAt;
        this.sequenceNumber = sequenceNumber;
        this.iban = iban;
    }

    public UUID getEventId() {
        return eventId;
    }

    public UUID getAccountId() {
        return accountId;
    }

    public String getEventType() {
        return eventType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public long getSequenceNumber() {
        return sequenceNumber;
    }

    public String getIban() {
        return iban;
    }
}
