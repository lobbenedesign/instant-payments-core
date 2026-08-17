// Benchmark: apertura conto (POST /accounts).
// Ogni VU genera un IBAN univoco per evitare contese sullo stesso vincolo di unicità.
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

function randomIban(vu, iter) {
  const suffix = `${vu}${iter}`.padStart(16, "0").slice(-16);
  return `IT60X05428111${suffix}`;
}

export default function () {
  const body = JSON.stringify({
    iban: randomIban(__VU, __ITER),
    currency: "EUR",
  });
  const res = http.post(`${BASE_URL}/accounts`, body, {
    headers: { "Content-Type": "application/json" },
  });
  check(res, {
    "status is 201": (r) => r.status === 201,
    "has accountId": (r) => !!JSON.parse(r.body).accountId,
  });
}
