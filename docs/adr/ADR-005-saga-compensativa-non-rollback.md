# ADR-005 — Storno come nuova transazione compensativa, non rollback della originale

## Stato
Accettato

## Contesto
Il regolamento di un pagamento SEPA Instant è ottimistico: il ledger locale addebita e
accredita non appena il VoP passa, per rientrare nel budget di 10 secondi dell'IPR. La
conferma definitiva della banca ricevente (pacs.002) può arrivare in modo asincrono e, in
rari casi, essere un rifiuto tardivo (`RJCT`) — ad esempio per un controllo antifrode scattato
dopo il regolamento locale. Serve un modo per "disfare" un pagamento già scritto nel ledger.

## Decisione
`PaymentSaga.compensate` non tocca né cancella gli eventi del pagamento originale: registra
una **nuova transazione di segno opposto** con `transactionId = "REV-" + endToEndId`,
addebitando il conto che aveva ricevuto e accreditando quello che aveva pagato. Lo stato del
pagamento passa a `REVERSED`, non torna a uno stato precedente.

## Alternative scartate
- **Rollback/cancellazione degli eventi originali**: violerebbe l'invariante append-only del
  ledger (ADR-001) e renderebbe impossibile rispondere alla domanda "perché il saldo di questo
  conto è cambiato in quel momento" — un requisito di audit, non un dettaglio implementativo.
- **UPDATE dello stato del pagamento a "mai avvenuto"**: la banca ricevente e il cliente hanno
  già visto l'accredito/addebito per un intervallo di tempo reale; fingere che non sia mai
  successo è contabilmente scorretto e non riflette ciò che è realmente accaduto.

## Conseguenze
- Positive: la storia resta interamente ricostruibile — un pagamento stornato mostra
  esplicitamente sia il movimento originale sia quello compensativo, entrambi con il proprio
  timestamp e la propria causale.
- Negative: un conto può temporaneamente avere un saldo "sbagliato" fra il regolamento
  ottimistico e l'eventuale compensazione (tipicamente un intervallo di pochi secondi entro il
  budget IPR) — un compromesso esplicito e documentato, non un bug nascosto.
