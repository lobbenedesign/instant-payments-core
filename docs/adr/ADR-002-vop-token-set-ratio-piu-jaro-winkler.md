# ADR-002 — VoP: massimo fra Jaro-Winkler e token-set ratio, non una sola metrica

## Stato
Accettato

## Contesto
Lo schema EPC di Verification of Payee richiede di classificare il confronto fra il nome
beneficiario dichiarato dall'ordinante e il nome reale dell'intestatario dell'IBAN in
MATCH / CLOSE_MATCH / NO_MATCH. I nomi reali di aziende italiane variano in modo sistematico
per due ragioni indipendenti: piccoli refusi/abbreviazioni ("Forniture" vs "Fornitura") e
riordino dei token ("Bianchi Forniture" vs "Forniture Bianchi", o l'inversione ragione
sociale/nome proprio in alcune anagrafiche).

## Decisione
Il punteggio finale è il massimo fra due metriche calcolate sulla stessa coppia di nomi
normalizzati (forma giuridica rimossa, diacritici rimossi, maiuscolo):
- **Jaro-Winkler** sull'intera stringa: cattura bene i refusi di edit-distance ravvicinati,
  penalizza fortemente il riordino dei token.
- **Token-set ratio**: tokenizza entrambi i nomi, calcola l'intersezione dei token comuni e
  confronta le combinazioni intersezione/differenza — insensibile all'ordine dei token e alla
  presenza di token extra solo su un lato.

## Alternative scartate
- **Sola Jaro-Winkler**: penalizza ingiustamente il riordino dei token, un caso frequente
  nelle anagrafiche italiane (ditta individuale con nome e cognome invertiti).
- **Sola Levenshtein**: sensibile alla lunghezza della stringa in modo non lineare, meno
  adatta a nomi di lunghezza molto diversa (es. ragione sociale abbreviata vs estesa).
- **Un solo punteggio pesato (media)**: nasconde i casi in cui una metrica sbaglia
  sistematicamente per la struttura specifica dei due nomi; il massimo lascia che la
  metrica più adatta al caso specifico "vinca".

## Conseguenze
- Positive: gestisce sia i refusi sia il riordino senza dover mantenere due soglie separate;
  singola soglia calibrata (0.98 MATCH, 0.90 CLOSE_MATCH, sotto NO_MATCH) documentata in
  `application.yml`.
- Negative: il massimo di due metriche può essere più permissivo di quanto sarebbe una sola
  metrica ben calibrata — mitigato tenendo la soglia MATCH molto alta (0.98) così che un
  vero falso positivo richieda che *entrambe* le metriche si sbaglino nello stesso modo,
  evento raro nella pratica.
