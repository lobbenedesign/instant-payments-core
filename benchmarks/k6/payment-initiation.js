// Benchmark: avvio pagamento (POST /payments).
//
// Nota onesta: questo ambiente non ha un endpoint di deposito (nessun modo di
// finanziare un conto via API), quindi ogni pagamento viene rifiutato per fondi
// insufficienti — ma solo DOPO aver eseguito per intero il matching VoP e il
// tentativo di lettura/scrittura sul ledger (vedi PaymentSettlementTransactions,
// il controllo saldo avviene dentro la transazione di settlement). Misura quindi
// il percorso completo VoP + tentativo di transazione + rollback + registrazione
// del rifiuto in una nuova transazione — non il percorso di settlement riuscito,
// che richiederebbe un conto già finanziato.
import http from "k6/http";
import { check } from "k6";

export const options = {
  vus: 20,
  duration: "20s",
  thresholds: {
    http_req_failed: ["rate<0.01"],
  },
};

const BASE_URL = __ENV.BASE_URL || "http://localhost:8015";
const ACCOUNT_PAIRS = 10;

function openAccount(suffix) {
  const res = http.post(
    `${BASE_URL}/accounts`,
    JSON.stringify({ iban: `IT60X0542811${suffix.padStart(10, "0")}`, currency: "EUR" }),
    { headers: { "Content-Type": "application/json" } }
  );
  return JSON.parse(res.body).accountId;
}

export function setup() {
  const pairs = [];
  for (let i = 0; i < ACCOUNT_PAIRS; i++) {
    const debtor = openAccount(`d${i}`);
    const creditor = openAccount(`c${i}`);
    pairs.push({ debtor, creditor });
  }
  return { pairs };
}

export default function (data) {
  const pair = data.pairs[(__VU + __ITER) % data.pairs.length];
  const body = JSON.stringify({
    endToEndId: `bench-${__VU}-${__ITER}-${Date.now()}`,
    debtorAccountId: pair.debtor,
    creditorAccountId: pair.creditor,
    amount: 10.0,
    currency: "EUR",
    declaredCreditorName: "Mario Rossi",
    actualCreditorAccountHolderName: "Mario Rossi",
  });
  const res = http.post(`${BASE_URL}/payments`, body, {
    headers: { "Content-Type": "application/json" },
  });
  check(res, {
    "status is 200": (r) => r.status === 200,
    "vop matched": (r) => JSON.parse(r.body).vopOutcome === "MATCH",
  });
}
