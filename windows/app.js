// Alarmedd Windows Companion — Offline HMAC-SHA1 TOTP (matches Android TotpEngine.kt)
const WINDOW_SECONDS = 600; // 10 minutes
const BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
const KEY_SECRET = "alarmedd_shared_secret";
const KEY_ALARMS = "alarmedd_saved_alarms";

let currentOtp = "";
let selectedAlarmId = "";

function base32Decode(input) {
  const clean = input.toUpperCase().replace(/[^A-Z2-7]/g, "");
  const bytes = [];
  let buffer = 0;
  let bitsLeft = 0;
  for (const c of clean) {
    const val = BASE32_ALPHABET.indexOf(c);
    if (val < 0) continue;
    buffer = (buffer << 5) | val;
    bitsLeft += 5;
    if (bitsLeft >= 8) {
      bytes.push((buffer >> (bitsLeft - 8)) & 0xff);
      bitsLeft -= 8;
    }
  }
  return new Uint8Array(bytes);
}

async function generateOtp(secretBase32, alarmId, windowIndex) {
  const keyBytes = base32Decode(secretBase32);
  const cryptoKey = await crypto.subtle.importKey(
    "raw",
    keyBytes,
    { name: "HMAC", hash: "SHA-1" },
    false,
    ["sign"]
  );
  const msg = new TextEncoder().encode(`${alarmId.trim()}:${windowIndex}`);
  const sig = new Uint8Array(await crypto.subtle.sign("HMAC", cryptoKey, msg));
  const offset = sig[sig.length - 1] & 0x0f;
  const binary =
    ((sig[offset] & 0x7f) << 24) |
    ((sig[offset + 1] & 0xff) << 16) |
    ((sig[offset + 2] & 0xff) << 8) |
    (sig[offset + 3] & 0xff);
  return String(binary % 1_000_000).padStart(6, "0");
}

function getSecret() {
  return localStorage.getItem(KEY_SECRET) || "";
}

function getSavedAlarms() {
  try {
    return JSON.parse(localStorage.getItem(KEY_ALARMS) || "[]");
  } catch {
    return [];
  }
}

function saveAlarms(list) {
  localStorage.setItem(KEY_ALARMS, JSON.stringify(list));
}

function renderStatus() {
  const pill = document.getElementById("statusPill");
  const hasSecret = Boolean(getSecret());
  pill.textContent = hasSecret ? "PAIRED" : "UNPAIRED";
  pill.className = `pill ${hasSecret ? "pill-ok" : "pill-warn"}`;
}

function renderAlarmChips() {
  const container = document.getElementById("savedAlarms");
  const list = getSavedAlarms();
  container.innerHTML = "";
  list.forEach((id) => {
    const btn = document.createElement("button");
    btn.className = `chip mono ${id === selectedAlarmId ? "selected" : ""}`;
    btn.textContent = id.slice(0, 8).toUpperCase();
    btn.title = id;
    btn.onclick = () => {
      selectedAlarmId = id;
      document.getElementById("alarmIdInput").value = id;
      renderAlarmChips();
      tick();
    };
    container.appendChild(btn);
  });
}

function renderFlaps(code) {
  const flaps = document.querySelectorAll("#flapBoard .flap");
  const chars = code.length === 6 ? code.split("") : ["-", "-", "-", "-", "-", "-"];
  flaps.forEach((el, idx) => {
    if (el.textContent !== chars[idx]) {
      el.textContent = chars[idx];
      el.classList.add("flip");
      setTimeout(() => el.classList.remove("flip"), 250);
    }
  });
}

async function tick() {
  const secret = getSecret();
  const nowSec = Math.floor(Date.now() / 1000);
  const windowIndex = Math.floor(nowSec / WINDOW_SECONDS);
  const remaining = WINDOW_SECONDS - (nowSec % WINDOW_SECONDS);

  const mins = Math.floor(remaining / 60);
  const secs = String(remaining % 60).padStart(2, "0");
  document.getElementById("windowCountdown").textContent = `${mins}:${secs}`;
  document.getElementById("progressBar").style.width = `${(remaining / WINDOW_SECONDS) * 100}%`;

  const alarmId = selectedAlarmId || document.getElementById("alarmIdInput").value.trim();
  const label = document.getElementById("activeAlarmLabel");

  if (!secret) {
    label.textContent = "Pair laptop first";
    renderFlaps("");
    currentOtp = "";
    return;
  }
  if (!alarmId) {
    label.textContent = "Enter Alarm ID";
    renderFlaps("");
    currentOtp = "";
    return;
  }

  label.textContent = `ID: ${alarmId.slice(0, 8).toUpperCase()}`;
  currentOtp = await generateOtp(secret, alarmId, windowIndex);
  renderFlaps(currentOtp);
}

// Tabs
document.querySelectorAll(".tab").forEach((tab) => {
  tab.addEventListener("click", () => {
    document.querySelectorAll(".tab").forEach((t) => t.classList.remove("active"));
    document.querySelectorAll(".panel").forEach((p) => p.classList.remove("active"));
    tab.classList.add("active");
    document.getElementById(`tab-${tab.dataset.tab}`).classList.add("active");
  });
});

// Alarm ID actions
document.getElementById("saveAlarmBtn").addEventListener("click", () => {
  const val = document.getElementById("alarmIdInput").value.trim();
  if (!val) return;
  const list = Array.from(new Set([val, ...getSavedAlarms()])).slice(0, 8);
  saveAlarms(list);
  selectedAlarmId = val;
  renderAlarmChips();
  tick();
});

// Copy OTP
document.getElementById("copyOtpBtn").addEventListener("click", async () => {
  if (!currentOtp) return;
  await navigator.clipboard.writeText(currentOtp).catch(() => {});
  const fb = document.getElementById("copyFeedback");
  fb.textContent = `Copied ${currentOtp} to clipboard!`;
  setTimeout(() => (fb.textContent = "10-minute window • Works 100% offline"), 2000);
});

// Pairing actions
document.getElementById("saveSecretBtn").addEventListener("click", () => {
  const raw = document.getElementById("secretInput").value.toUpperCase().replace(/[^A-Z2-7]/g, "");
  if (raw.length < 16) {
    document.getElementById("pairFeedback").textContent = "Secret looks too short (use the full Base32 key from Android).";
    return;
  }
  localStorage.setItem(KEY_SECRET, raw);
  document.getElementById("pairFeedback").textContent = "Paired! Saved locally on this laptop.";
  renderStatus();
  tick();
});

document.getElementById("clearSecretBtn").addEventListener("click", () => {
  localStorage.removeItem(KEY_SECRET);
  document.getElementById("secretInput").value = "";
  document.getElementById("pairFeedback").textContent = "Unpaired.";
  renderStatus();
  tick();
});

// Init
document.getElementById("secretInput").value = getSecret();
const saved = getSavedAlarms();
if (saved.length > 0) {
  selectedAlarmId = saved[0];
  document.getElementById("alarmIdInput").value = saved[0];
}
renderStatus();
renderAlarmChips();
tick();
setInterval(tick, 1000);
