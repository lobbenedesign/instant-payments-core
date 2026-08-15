package it.bancasandbox.instantpayments.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.time.Instant;

/** Scrittura dell'outbox: da chiamare sempre dentro la transazione che aggiorna il ledger. */
@Component
public class OutboxWriter {

    private final OutboxEventRepository repository;
    private final ObjectMapper objectMapper;

    public OutboxWriter(OutboxEventRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    public void append(String aggregateId, String eventType, Object payload) {
        try {
            String json = objectMapper.writeValueAsString(payload);
            repository.save(new OutboxEventEntity(aggregateId, eventType, json, Instant.now()));
        } catch (Exception e) {
            throw new IllegalStateException("Impossibile serializzare l'evento outbox " + eventType, e);
        }
    }
}
