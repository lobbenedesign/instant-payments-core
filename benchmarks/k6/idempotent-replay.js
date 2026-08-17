// Benchmark: rispedizione dello stesso EndToEndId (idempotenza).
// Un solo pagamento viene creato una volta in setup(); ogni richiesta successiva
// rispedisce l'identica richiesta e deve colpire il percorso rapido
// `findByEndToEndId` (nessun nuovo matching VoP, nessuna nuova scrittura sul
// ledger) — questo benchmark misura quel percorso, non quello di creazione.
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

export function setup() {
  const debtor = JSON.parse(
    http.post(`${BASE_URL}/accounts`, JSON.stringify({ iban: "IT60X0542811109999999999", currency: "EUR" }), {
      headers: { "Content-Type": "application/json" },
    }).body
  ).accountId;
  const creditor = JSON.parse(
    http.post(`${BASE_URL}/accounts`, JSON.stringify({ iban: "IT60X0542811108888888888", currency: "EUR" }), {
      headers: { "Content-Type": "application/json" },
    }).body
  ).accountId;

  const paymentBody = {
    endToEndId: "bench-idempotent-fixed-id",
    debtorAccountId: debtor,
    creditorAccountId: creditor,
    amount: 10.0,
    currency: "EUR",
    declaredCreditorName: "Mario Rossi",
    actualCreditorAccountHolderName: "Mario Rossi",
  };
  http.post(`${BASE_URL}/payments`, JSON.stringify(paymentBody), {
    headers: { "Content-Type": "application/json" },
  });
  return { paymentBody };
}

export default function (data) {
  const res = http.post(`${BASE_URL}/payments`, JSON.stringify(data.paymentBody), {
    headers: { "Content-Type": "application/json" },
  });
  check(res, {
    "status is 200": (r) => r.status === 200,
    "same endToEndId returned": (r) => JSON.parse(r.body).endToEndId === "bench-idempotent-fixed-id",
  });
}
