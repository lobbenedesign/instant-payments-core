# ADR-004 — Outbox transazionale, non two-phase commit, per pubblicare su Kafka

## Stato
Accettato

## Contesto
Ogni pagamento regolato deve produrre due effetti che devono essere coerenti fra loro:
il commit sul ledger PostgreSQL (fonte di verità dello stato) e la pubblicazione di un
evento su Kafka (`PaymentSettled` / `PaymentRejected` / `PaymentReversed`) per i consumatori
a valle (notifiche, reportistica DORA, reconciliation). Database e broker sono due sistemi
transazionali distinti: non esiste un commit atomico nativo che copra entrambi. Se si scrive
prima nel DB e poi si pubblica su Kafka con due operazioni separate, un crash fra le due
lascia il ledger aggiornato ma l'evento mai pubblicato (o viceversa, con un two-phase commit
mal gestito) — il classico *dual-write problem*.

## Decisione
Si usa il pattern **outbox transazionale**: la riga da pubblicare (`OutboxEventEntity`) viene
scritta nella stessa transazione JPA del commit sul ledger (`PaymentSettlementTransactions`,
`@Transactional`). Un processo separato (`OutboxPublisher`, polling schedulato ogni 500ms)
legge le righe con `published_at IS NULL`, le pubblica su Kafka e le marca come pubblicate.
Se il publish fallisce, la riga resta non pubblicata e viene ritentata al giro successivo:
pubblicazione *at-least-once*, i consumer devono essere idempotenti sull'`eventId` contenuto
nel payload (lo stesso principio di ADR-003 applicato lato consumer).

## Alternative scartate
- **Two-phase commit (2PC) fra PostgreSQL e Kafka**: Kafka non supporta XA/2PC in modo nativo
  e affidabile in produzione; anche disponendo di un coordinatore XA, il 2PC introduce un
  accoppiamento sincrono fra i due sistemi che degrada la disponibilità del pagamento se Kafka
  è lento o irraggiungibile — inaccettabile per un flusso con budget di 10 secondi imposto
  dall'IPR.
- **Scrivere su Kafka prima, sul DB dopo**: se il processo muore fra le due scritture, l'evento
  è pubblicato ma il ledger non riflette il pagamento — un consumer a valle crederebbe che il
  pagamento sia avvenuto quando non lo è, un errore molto più pericoloso del contrario.
- **Nessuna garanzia, "best effort" fire-and-forget**: perdite di eventi silenziose,
  inaccettabile per un sistema che alimenta reportistica di compliance.

## Conseguenze
- Positive: il DB resta l'unica fonte di verità, la pubblicazione è disaccoppiata e recuperabile,
  nessun evento può andare perso in modo silenzioso.
- Negative: latenza di pubblicazione fino a un `poll-interval-ms` (500ms di default) dopo il
  commit — accettabile perché il ledger, non l'evento Kafka, è ciò che determina l'esito
  regolamentare del pagamento entro i 10 secondi dell'IPR. I consumer devono tollerare
  duplicati occasionali (idempotenza lato consumer), non solo il producer.
