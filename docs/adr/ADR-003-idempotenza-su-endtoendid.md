# ADR-003 — Idempotenza sull'EndToEndId ISO 20022, non su un header separato

## Stato
Accettato

## Contesto
Un bonifico SEPA Instant può arrivare due volte al motore pagamenti per ragioni normali del
mondo reale: retry del client su timeout di rete, retry infrastrutturale a livello di load
balancer, o un utente che clicca due volte "invia" prima che la UI si aggiorni. Serve una
chiave di idempotenza univoca per riconoscere il duplicato prima di toccare il ledger.

## Decisione
La chiave di idempotenza applicativa è l'`EndToEndId` del messaggio ISO 20022 (`PmtId/EndToEndId`
in pain.001 e pacs.008), non un header HTTP `Idempotency-Key` generato lato client separato.
`PaymentRecordEntity` ha `end_to_end_id` come chiave primaria; `PaymentOrchestrator.initiate`
controlla prima l'esistenza del record e, se presente, restituisce l'esito già calcolato senza
rieseguire nulla.

## Alternative scartate
- **Header `Idempotency-Key` generato dal client ad ogni chiamata HTTP**: pattern comune nelle
  API REST generiche, ma qui introdurrebbe due identificatori paralleli per lo stesso
  pagamento (l'header e l'EndToEndId ISO 20022), con il rischio che divergano — quale dei due
  è la fonte di verità in un audit? L'EndToEndId è già un campo obbligatorio dello standard e
  ha esattamente la semantica di "riferimento univoco del pagamento lungo tutta la sua vita".
- **UUID generato server-side alla ricezione**: non risolve il problema, perché due richieste
  HTTP duplicate genererebbero due UUID distinti e quindi due pagamenti — bisogna comunque
  ancorarsi a un identificatore che il client garantisce stabile fra i retry.

## Conseguenze
- Positive: un solo identificatore per pagamento lungo tutto il suo ciclo di vita (iniziazione,
  stato, eventuale storno), coerente con l'obbligo ISO 20022 di propagare l'EndToEndId
  invariato dal pain.001 al pacs.008 al pacs.002.
- Negative: la responsabilità di generare un EndToEndId davvero univoco ricade sul chiamante
  (il canale digitale della banca ordinante); è una responsabilità che lo standard già gli
  assegna, quindi non è un onere aggiuntivo introdotto da questo sistema.
- Difesa in profondità: anche se l'idempotenza applicativa venisse bypassata, il vincolo
  unique `(account_id, transaction_id, event_type)` sulla tabella `ledger_event` impedisce
  comunque un doppio addebito o un doppio accredito sullo stesso conto (vedi ADR-001).
