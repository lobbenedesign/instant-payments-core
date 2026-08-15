package it.bancasandbox.instantpayments.payment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/**
 * Polling separato dalla transazione applicativa: legge le righe outbox non pubblicate e le
 * spedisce su Kafka, poi marca published_at. Se il publish fallisce la riga resta non
 * pubblicata e viene ritentata al giro successivo — pubblicazione at-least-once, i consumer
 * devono essere idempotenti sull'eventId contenuto nel payload.
 */
@Component
public class OutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    static final String TOPIC = "instant-payments.events";

    private final OutboxEventRepository repository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public OutboxPublisher(OutboxEventRepository repository, KafkaTemplate<String, String> kafkaTemplate) {
        this.repository = repository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Scheduled(fixedDelayString = "${instant-payments.outbox.poll-interval-ms:500}")
    public void publishPending() {
        List<OutboxEventEntity> pending = repository.findTop100ByPublishedAtIsNullOrderByCreatedAtAsc();
        for (OutboxEventEntity event : pending) {
            try {
                kafkaTemplate.send(TOPIC, event.getAggregateId(), event.getPayload()).get();
                event.markPublished(Instant.now());
                repository.save(event);
            } catch (Exception e) {
                log.warn("Pubblicazione outbox fallita per evento {}, sarà ritentata", event.getId(), e);
            }
        }
    }
}
