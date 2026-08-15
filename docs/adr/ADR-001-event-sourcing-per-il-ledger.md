# ADR-001 — Event sourcing per il ledger, non un saldo mutabile

## Stato
Accettato

## Contesto
Un conto bancario ha bisogno di un saldo corrente, ma anche di una storia auditabile e
ricostruibile di ogni movimento: è un requisito normativo (tracciabilità), non solo tecnico.
Le due opzioni considerate erano una tabella `account(balance)` aggiornata con `UPDATE`
atomici, oppure un log di eventi append-only da cui il saldo è sempre derivato.

## Decisione
Il ledger è event-sourced: la tabella `ledger_event` non ha mai un `UPDATE` o un `DELETE`,
solo `INSERT`. Il saldo di un conto (`Account.balance()`) non è mai letto da una colonna,
è sempre ricostruito facendo il replay ordinato degli eventi di quel conto.

## Alternative scartate
- **Saldo mutabile con `UPDATE ... SET balance = balance + ?`**: più semplice da scrivere,
  ma perde la storia (un `UPDATE` distruttivo non lascia traccia di *come* si è arrivati al
  saldo attuale) e rende impossibile un audit trail nativo senza una tabella di log parallela
  che rischia di andare fuori sincrono con il saldo.
- **CDC (Change Data Capture) su una tabella mutabile**: replica il log a valle invece che
  renderlo la fonte di verità; più infrastruttura per lo stesso risultato, e introduce un
  ritardo fra scrittura e disponibilità del log.

## Conseguenze
- Positive: audit trail nativo e gratuito, replay deterministico testabile (vedi
  `LedgerInvariantProperties`), nessun rischio di saldo e log che divergono perché sono la
  stessa cosa.
- Negative: leggere il saldo di un conto con una storia molto lunga richiede il replay di
  tutti i suoi eventi. Non è un problema alla scala di questo sandbox; in produzione si
  userebbero snapshot periodici (saldo cristallizzato a una certa sequence number, replay
  solo degli eventi successivi) — non implementato qui per restare nello scope dimostrabile.
