const STORAGE_KEY = "instantpayments.onboarding.dismissed.v1";
const THEME_KEY = "instantpayments.theme";

let accountRegistry = [];
let lastPaymentBody = null;

function initOnboarding() {
  const backdrop = document.getElementById("onboarding-backdrop");
  const dismissBtn = document.getElementById("onboarding-dismiss");
  let dismissed = false;
  try {
    dismissed = !!window.localStorage.getItem(STORAGE_KEY);
  } catch {
    dismissed = false;
  }
  if (!dismissed) backdrop.hidden = false;

  dismissBtn.addEventListener("click", () => {
    backdrop.hidden = true;
    try {
      window.localStorage.setItem(STORAGE_KEY, "1");
    } catch {
      // ignore
    }
  });
}

function initTheme() {
  let theme = "dark";
  try {
    theme = window.localStorage.getItem(THEME_KEY) || "dark";
  } catch {
    // ignore
  }
  document.documentElement.setAttribute("data-theme", theme);
  const btn = document.getElementById("theme-toggle");
  btn.textContent = theme === "dark" ? "☀︎" : "☾";
  btn.addEventListener("click", () => {
    const next = document.documentElement.getAttribute("data-theme") === "dark" ? "light" : "dark";
    document.documentElement.setAttribute("data-theme", next);
    btn.textContent = next === "dark" ? "☀︎" : "☾";
    try {
      window.localStorage.setItem(THEME_KEY, next);
    } catch {
      // ignore
    }
  });
}

function uuidv4() {
  return "xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx".replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0;
    const v = c === "x" ? r : (r & 0x3) | 0x8;
    return v.toString(16);
  });
}

async function postJson(url, body) {
  const res = await fetch(url, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body),
  });
  const text = await res.text();
  let parsed = null;
  try {
    parsed = text ? JSON.parse(text) : null;
  } catch {
    parsed = null;
  }
  return { ok: res.ok, status: res.status, body: parsed };
}

function renderRegistry() {
  const container = document.getElementById("account-registry");
  container.innerHTML = accountRegistry
    .map(
      (a, i) => `
      <div class="registry-item" data-index="${i}">
        <span><span class="registry-role">${a.role}</span> ${a.accountId}</span>
        <span>${a.balance} ${a.currency}</span>
      </div>
    `
    )
    .join("");
  container.querySelectorAll(".registry-item").forEach((el) => {
    el.addEventListener("click", () => {
      const account = accountRegistry[Number(el.dataset.index)];
      const target = account.role === "debitore" ? "debtorAccountId" : "creditorAccountId";
      document.querySelector(`#payment-form input[name="${target}"]`).value = account.accountId;
    });
  });
}

async function submitAccount(event) {
  event.preventDefault();
  const form = event.target;
  const data = Object.fromEntries(new FormData(form).entries());
  const box = document.getElementById("account-result");
  box.textContent = "Apertura in corso...";
  const { ok, status, body } = await postJson("/accounts", data);
  if (!ok) {
    box.textContent = `Errore ${status}: ${body?.message || "richiesta fallita"}`;
    return;
  }
  box.textContent = `Conto aperto: ${body.accountId}\nSaldo: ${body.balance} ${body.currency}`;
  const role = accountRegistry.length % 2 === 0 ? "debitore" : "creditore";
  accountRegistry.push({ ...body, role });
  renderRegistry();
}

function buildPaymentBody(form) {
  const data = Object.fromEntries(new FormData(form).entries());
  return {
    endToEndId: data.endToEndId,
    debtorAccountId: data.debtorAccountId,
    creditorAccountId: data.creditorAccountId,
    amount: data.amount,
    currency: data.currency,
    declaredCreditorName: data.declaredCreditorName,
    actualCreditorAccountHolderName: data.actualCreditorAccountHolderName,
  };
}

function renderPaymentResult(box, result) {
  if (result.body && result.body.status) {
    const p = result.body;
    box.innerHTML =
      `<span class="status-pill ${p.status.toLowerCase()}">${p.status}</span>\n` +
      `endToEndId: ${p.endToEndId}\n` +
      `esito VoP: ${p.vopOutcome}\n` +
      (p.rejectionReason ? `motivo rifiuto: ${p.rejectionReason}` : "");
  } else {
    box.innerHTML = `<span class="status-pill rejected">${result.status}</span>\n${result.body?.code || ""}: ${result.body?.message || "richiesta fallita"}`;
  }
}

async function submitPayment(event) {
  event.preventDefault();
  const form = event.target;
  const body = buildPaymentBody(form);
  lastPaymentBody = body;
  const box = document.getElementById("payment-result");
  box.textContent = "Invio in corso...";
  const result = await postJson("/payments", body);
  renderPaymentResult(box, result);
}

async function retryPayment() {
  const box = document.getElementById("payment-result");
  if (!lastPaymentBody) {
    box.textContent = "Avvia prima un pagamento, poi ripetilo per testare l'idempotenza.";
    return;
  }
  box.textContent = "Rinvio della stessa identica richiesta...";
  const result = await postJson("/payments", lastPaymentBody);
  renderPaymentResult(box, result);
}

async function submitCompensate(event) {
  event.preventDefault();
  const form = event.target;
  const data = Object.fromEntries(new FormData(form).entries());
  const box = document.getElementById("compensate-result");
  box.textContent = "Compensazione in corso...";
  const result = await postJson(`/payments/${encodeURIComponent(data.endToEndId)}/compensate`, {
    reason: data.reason,
  });
  renderPaymentResult(box, result);
}

function main() {
  initOnboarding();
  initTheme();
  document.getElementById("e2e-id").value = uuidv4();
  document.getElementById("account-form").addEventListener("submit", submitAccount);
  document.getElementById("payment-form").addEventListener("submit", submitPayment);
  document.getElementById("retry-payment").addEventListener("click", retryPayment);
  document.getElementById("compensate-form").addEventListener("submit", submitCompensate);
}

main();
