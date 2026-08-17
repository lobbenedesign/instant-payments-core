# instant-payments-core

## In breve

Leggendo articoli online sul mercato bancario mi sono chiesto come potrebbe essere
organizzato davvero un motore di pagamenti istantanei conforme alle regole europee
(SEPA Instant, obbligo di risposta entro 10 secondi, verifica del beneficiario prima di
muovere denaro). Questo repository è la mia risposta: non una descrizione, ma un backend
Java/Spring reale che apre conti, verifica il nome del beneficiario contro l'intestatario
reale del conto, muove denaro su un ledger a partita doppia, e garantisce che lo stesso
pagamento non venga mai eseguito due volte per errore — con una console per vederlo
succedere dal vivo, non solo negli endpoint API.

**A cosa può servire**: è un esempio concreto (non un prodotto pronto per produzione) di
come si costruiscono tre garanzie che ogni sistema di pagamento reale deve avere:
idempotenza, verifica del beneficiario, e un ledger che non perde né duplica soldi anche
sotto retry. Utile per chi vuole vedere quei concetti implementati, testati e verificati
dal vivo invece che solo spiegati in un articolo.

![Onboarding della console operativa](docs/screenshots/console.png)

![Apertura conti e avvio pagamento con verifica del beneficiario dal vivo](docs/screenshots/console-in-use.png)

---

Primo repository dell'ecosistema `banca-sandbox`, un portfolio di sette repository
bancari indipendenti — vedi [banca-sandbox](https://github.com/lobbenedesign/banca-sandbox)
per la mappa completa.

## 1. Il problema e l'aggancio normativo

L'Instant Payments Regulation (IPR) impone alle banche europee di regolare i bonifici
istantanei entro **10 secondi** e di eseguire il controllo nome↔IBAN (**Verification of
Payee**) prima di autorizzare il pagamento, con schema di matching in stile EPC
(MATCH / CLOSE_MATCH / NO_MATCH). Le banche italiane stanno riscrivendo i motori di
pagamento per conformarsi: questo repository dimostra i tre pezzi tecnici che quella
riscrittura richiede — parsing ISO 20022 reale, VoP, e un ledger che garantisce
idempotenza e nessun doppio addebito sotto retry.

**Cosa NON fa questo progetto** (dichiarato per onestà, non per omissione):
non implementa la connessione reale allo schema EPC SCT Inst, non gestisce multi-valuta,
non ha un livello di autenticazione/autorizzazione (fuori scope per un sandbox dimostrativo),
e il regolamento fra le due gambe del pagamento è semplificato a un trasferimento interno
fra due conti dello stesso ledger anche quando concettualmente rappresenta due banche
diverse — vedi [ADR-005](docs/adr/ADR-005-saga-compensativa-non-rollback.md) per come questo
si concilia comunque con un pattern di saga compensativa realistico.

## 2. Architettura

```
                    ┌─────────────────────────┐
  pain.001 XML ───► │   Pain001Parser          │
                    └───────────┬──────────────┘
                                │ PaymentRequest
                                ▼
                    ┌─────────────────────────┐      NO_MATCH
                    │   VopEngine              │ ───────────────┐
                    │ (Jaro-Winkler ⊔ token-   │                │
                    │  set ratio, soglie EPC)  │                ▼
                    └───────────┬──────────────┘        PaymentSettlementTransactions
                        MATCH / CLOSE_MATCH               .reject()  → PaymentRecord(REJECTED)
                                ▼                                      + outbox PaymentRejected
                    ┌─────────────────────────┐
                    │ PaymentSettlementTx      │
                    │  .settle()               │
                    │  ledgerService.transfer()│──► ledger_event (append-only, partita doppia)
                    │  + PaymentRecord(SETTLED)│
                    │  + outbox PaymentSettled │
                    └───────────┬──────────────┘
                                │ (stessa transazione DB)
                                ▼
                    ┌─────────────────────────┐   poll 500ms   ┌──────────┐
                    │   outbox_event           │ ─────────────►│  Kafka    │
                    │   (published_at IS NULL) │  OutboxPub-    │  topic    │
                    └─────────────────────────┘   lisher       └──────────┘
                                ▲
                    rifiuto tardivo pacs.002 (RJCT)
                                │
                    ┌─────────────────────────┐
                    │   PaymentSaga.compensate │──► ledger_event REV-<id>
                    │   (nuova tx di segno     │    PaymentRecord → REVERSED
                    │    opposto, non rollback)│
                    └─────────────────────────┘
```

Il ledger (`domain/`) non conosce nulla di pagamenti, ISO 20022 o VoP: espone solo
`Account.debit/credit` con invarianti contabili pure. `payment/` orchestra i tre pezzi;
`iso20022/` e `vop/` sono librerie senza stato, testabili in isolamento.

## 3. Numeri misurati

Numeri dalla suite di test eseguita in locale (JDK 21, Maven, `mvn test`), non stime:

| Cosa | Valore |
|---|---|
| Test totali | 18 (JUnit 5 + jqwik), tutti verdi |
| Iterazioni della property sull'invariante contabile | 1000 sequenze casuali di trasferimenti (1–40 movimenti ciascuna, importi 0,01–100,00 €), 0 fallimenti |
| Golden test ISO 20022 | 5, su fixture fedeli a pain.001.001.09 / pacs.008.001.08 / pacs.002.001.10 |
| Copertura scenari VoP | 6 casi (match esatto, forma giuridica diversa, token riordinati, refuso, nomi diversi, diacritici) |
| Tempo di build (`mvn package -DskipTests`) | ~10s a freddo su hardware locale |

### Benchmark di carico (k6)

Eseguito dal vivo (`make benchmark`, 20 VU per 20s ciascuno) contro l'app reale con
PostgreSQL locale in esecuzione (Kafka non disponibile in questo ambiente — l'outbox
scrive comunque sul database, la pubblicazione Kafka fallisce in background senza
bloccare la richiesta, vedi `docs/adr/ADR-004-perche-outbox-e-non-2pc.md`):

| Scenario | Throughput | p90 | p95 | Errori |
|---|---|---|---|---|
| Apertura conto (`POST /accounts`) | **470 req/s** | 70,6ms | 87,1ms | 0% |
| Avvio pagamento (`POST /payments`, VoP + tentativo settlement + rifiuto per fondi insufficienti) | **318 req/s** | 96,3ms | 115,4ms | 0% |
| Rispedizione stesso pagamento (idempotenza sull'EndToEndId) | **2.407 req/s** | 15,0ms | 45,4ms | 0% |

Il divario fra il secondo e il terzo scenario (318 → 2.407 req/s, **7,6× più veloce**) è la
prova misurata — non dichiarata — che l'idempotenza sull'EndToEndId (ADR-003) evita
davvero il lavoro pesante (matching VoP, tentativo di transazione sul ledger) quando la
stessa richiesta arriva due volte: il percorso rapido `findByEndToEndId` è l'unica cosa
eseguita.

**Nota onesta sullo scenario di pagamento**: questo ambiente non ha un endpoint di
deposito (nessun modo di finanziare un conto via API), quindi ogni pagamento benchmarkato
viene rifiutato per fondi insufficienti — ma solo *dopo* aver eseguito per intero il
matching VoP e il tentativo di scrittura sul ledger (il controllo saldo avviene dentro la
transazione di settlement, vedi `PaymentSettlementTransactions`). Misura quindi il
percorso completo tranne il commit finale degli eventi di ledger riusciti — non il
percorso di settlement completato, che richiederebbe un conto già finanziato. Script in
`benchmarks/k6/`, ciascuno con questa stessa nota inline dove rilevante.

### CI/CD: build, test, e deploy smoke test

`.github/workflows/ci.yml` ha due job: `build-and-test` (build Maven + suite di test,
invariata) e un secondo job **`deploy-smoke-test`** che fa il passo successivo — non solo
"il codice compila", ma "l'immagine Docker che verrebbe deployata funziona davvero":
costruisce l'immagine dal `Dockerfile` del repository, avvia lo stack completo con
`docker compose up` (Postgres + Kafka reali, non mock), aspetta che l'app risponda, poi
esegue lo stesso smoke test end-to-end verificato manualmente in questa sessione (apri
due conti, avvia un pagamento, verifica che l'esito VoP sia `MATCH`) prima di far
terminare lo stack.

**Nota onesta**: questo job non è stato eseguito in questa sessione — l'ambiente di
sviluppo qui non ha Docker disponibile (vedi `dora-resilience-platform` per lo stesso
vincolo). La sintassi YAML è stata validata (`yaml.safe_load`), e la logica dello smoke
test replica esattamente i comandi `curl` eseguiti a mano contro l'app reale per produrre
i numeri di benchmark sopra — non codice mai provato, ma non ancora provato *in questa
esatta forma* su un runner GitHub Actions con Docker.

## 4. Come si esegue

```bash
make demo
# equivalente a: docker compose up --build
```

Avvia PostgreSQL, Kafka (Redpanda) e l'applicazione su `http://localhost:8080`.
Aprendo `http://localhost:8080/` nel browser si trova anche una **console
operativa** (HTML/JS statico servito da Spring Boot, nessuna build): apri
due conti — gli ID si copiano da soli nel modulo di pagamento cliccando la
riga — avvia un pagamento e vedi l'esito completo (stato, esito VoP, motivo
di rifiuto), poi usa **"Ripeti stesso pagamento"** per rispedire
l'identica richiesta e vedere dal vivo che l'idempotenza sull'EndToEndId
(ADR-003) restituisce lo stesso risultato senza rieseguire il pagamento —
invece di doverlo dedurre leggendo il codice. Tema chiaro/scuro con
palette dedicata (blu acciaio/ciano, distinta dagli altri sei repository
del portfolio). Una modale al primo accesso spiega cosa fa la console e
perché esiste, persistita in `localStorage`.

Poi, da riga di comando:

```bash
# apri due conti
curl -s -X POST localhost:8080/accounts -H 'Content-Type: application/json' \
  -d '{"iban":"IT60X0542811101000000123456","currency":"EUR"}'
curl -s -X POST localhost:8080/accounts -H 'Content-Type: application/json' \
  -d '{"iban":"IT28W8000000292100645211151","currency":"EUR"}'

# inizia un pagamento (sostituisci i due UUID restituiti sopra)
curl -s -X POST localhost:8080/payments -H 'Content-Type: application/json' -d '{
  "endToEndId": "E2E-INV-2026-00842",
  "debtorAccountId": "<uuid-conto-1>",
  "creditorAccountId": "<uuid-conto-2>",
  "amount": 1500.00,
  "currency": "EUR",
  "declaredCreditorName": "Bianchi Forniture S.p.A.",
  "actualCreditorAccountHolderName": "Bianchi Forniture S.p.A."
}'
```

Solo i test (senza Docker):

```bash
./mvnw test
```

## 5. Cosa ho imparato e limiti noti

- Il bug più insidioso incontrato è stato la **self-invocation di Spring AOP**: mettere
  `@Transactional` su due metodi della stessa classe chiamati con `this.metodo()` dall'interno
  della classe stessa bypassa silenziosamente il proxy — nessun errore, semplicemente nessuna
  transazione. Risolto isolando i confini transazionali in `PaymentSettlementTransactions`,
  un bean separato da `PaymentOrchestrator`.
- L'invariante contabile "la somma dei movimenti di un trasferimento è zero" è più facile da
  violare per errore di quanto sembri — un `Money` con scala sbagliata o un arrotondamento
  silenzioso in un punto rompe tutto. Per questo `Money` normalizza la scala nel costruttore e
  rifiuta arrotondamenti impliciti (`RoundingMode.UNNECESSARY`).
- Limite noto: nessun meccanismo di snapshot per il replay degli eventi (vedi
  [ADR-001](docs/adr/ADR-001-event-sourcing-per-il-ledger.md)) — accettabile alla scala di
  questo sandbox, da rivedere se il volume di eventi per conto crescesse molto.
- Limite noto: la soglia VoP (0.98 / 0.90) è impostata per giudizio ingegneristico, non
  calibrata su un dataset reale di ragioni sociali italiane con errori etichettati — in
  produzione andrebbe validata così.

## 6. Architecture Decision Records

- [ADR-001 — Event sourcing per il ledger](docs/adr/ADR-001-event-sourcing-per-il-ledger.md)
- [ADR-002 — VoP: massimo fra Jaro-Winkler e token-set ratio](docs/adr/ADR-002-vop-token-set-ratio-piu-jaro-winkler.md)
- [ADR-003 — Idempotenza sull'EndToEndId](docs/adr/ADR-003-idempotenza-su-endtoendid.md)
- [ADR-004 — Perché outbox e non 2PC](docs/adr/ADR-004-perche-outbox-e-non-2pc.md)
- [ADR-005 — Saga compensativa, non rollback](docs/adr/ADR-005-saga-compensativa-non-rollback.md)
- [ADR-006 — Nessun Redis, nessuna blockchain](docs/adr/ADR-006-nessun-redis-nessuna-blockchain.md)
