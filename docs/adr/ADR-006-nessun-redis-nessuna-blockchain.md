# ADR 006 — Nessun Redis, nessuna blockchain

## Stato
Accettata

## Contesto
Due domande distinte, sollevate esplicitamente: serve un sistema stile
Redis? Serve una blockchain? Questo repository è anche l'unico del
portfolio con un vero event-sourced ledger (ADR-001) e un pattern outbox
(ADR-004), quindi la risposta è più sfumata che negli altri sei.

## Decisione: Redis — non nello scope attuale, ma la cache di lettura è il candidato più concreto del portfolio
Non aggiunto. Il ledger event-sourced (ADR-001) ricostruisce il saldo di
un conto ripercorrendo la sequenza di eventi — corretto per correttezza,
ma significa che ogni lettura del saldo (`GET /accounts/{id}`) paga il
costo di quella ricostruzione. A basso volume (una demo, poche migliaia di
eventi per conto) il costo è trascurabile; a volume di produzione, con
milioni di conti e uno storico lungo per conto, è esattamente il tipo di
problema che una **read-model cache** (Redis, o una projection materializzata
in un secondo store) risolve: tenere il saldo corrente calcolato e
disponibile in O(1), invalidato o aggiornato a ogni nuovo evento, invece di
ricalcolarlo da zero a ogni lettura. Questo è diverso dal motivo per cui
Redis servirebbe negli altri repository del portfolio (rate limiting,
sessioni, cache di embedding) — qui il problema specifico è "materializzare
una projection da un event log", un pattern CQRS classico.

Non implementato qui perché il volume di questa demo (poche transazioni,
generate una tantum) non rende quel costo misurabile — aggiungere Redis
ora avrebbe significato scrivere un layer di cache mai stressato da un
carico che ne giustificasse l'esistenza.

## Decisione: outbox/Kafka non è "la nostra blockchain" — sono cose diverse
Vale la pena essere espliciti: questo repository usa già un pattern outbox
(ADR-004) con eventi pubblicati su Kafka, e potrebbe sembrare "quasi un
ledger distribuito". Non lo è: Kafka qui è un bus di eventi per la
comunicazione asincrona tra un solo scrittore autoritativo (questo
servizio) e i suoi consumer — non un meccanismo di consenso fra scrittori
paritari. La banca resta l'unica autorità che decide se un evento di
ledger è valido; Kafka distribuisce quella decisione, non la negozia.

## Decisione: blockchain — non pertinente
Non aggiunta, per lo stesso motivo dato sopra e negli ADR equivalenti
degli altri sei repository del portfolio: un pagamento SEPA Instant ha
un'unica banca mittente e un'unica banca ricevente che si fidano di un
sistema di regolamento centrale (o di accordi bilaterali/multilaterali
esistenti, es. TIPS/RT1) — non un problema di consenso distribuito senza
autorità che una blockchain risolverebbe meglio di un ledger event-sourced
con outbox verso un bus di messaggistica.

## Conseguenze
- Nessun cambiamento di codice da questo ADR.
- Se il volume di lettura del saldo diventasse misurabilmente costoso, il
  primo cambiamento architetturale sarebbe una projection materializzata
  (in Redis o in una tabella di proiezione dedicata) aggiornata da un
  consumer degli stessi eventi outbox già pubblicati — non una riscrittura
  del ledger, un consumer aggiuntivo dello stream che esiste già.
