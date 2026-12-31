'use strict';

const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const express = require('express');

// Optional production packages (graceful fallback if not installed yet)
let argon2 = null;
try { argon2 = require('argon2'); } catch (_) {}
let cron = null;
try { cron = require('node-cron'); } catch (_) {}
let redisPkg = null;
try { redisPkg = require('redis'); } catch (_) {}

const PORT = Number(process.env.PORT) || 8080;
const ALLOWED_ORIGIN = process.env.ALLOWED_ORIGIN || '*';
const META_PHONE_NUMBER_ID = (process.env.META_PHONE_NUMBER_ID || '').trim();
const META_ACCESS_TOKEN = (process.env.META_ACCESS_TOKEN || '').trim();
const VERIFY_TOKEN = (process.env.VERIFY_TOKEN || '').trim();
const META_DEFAULT_TEMPLATE = (process.env.META_DEFAULT_TEMPLATE || '').trim();
const JWT_SECRET = process.env.JWT_SECRET || crypto.randomBytes(32).toString('hex');
const DATA_DIR = path.join(__dirname, 'data');
const DATA_FILE = path.join(DATA_DIR, 'store.json');
const BACKUP_DIR = path.join(DATA_DIR, 'backups');

fs.mkdirSync(BACKUP_DIR, { recursive: true });

// ---------------------------------------------------------------------------
// 1. Password Hashing (Argon2id if installed, else Node built-in scrypt)
// ---------------------------------------------------------------------------
async function hashPassword(plain) {
  if (argon2) {
    return argon2.hash(plain, { type: argon2.argon2id });
  }
  const salt = crypto.randomBytes(16).toString('hex');
  const buf = crypto.scryptSync(String(plain), salt, 64).toString('hex');
  return `scrypt:${salt}:${buf}`;
}

async function verifyPassword(plain, stored) {
  if (!stored) return false;
  if (stored.startsWith('$argon2') && argon2) {
    return argon2.verify(stored, plain);
  }
  if (stored.startsWith('scrypt:')) {
    const [, salt, hex] = stored.split(':');
    const actual = crypto.scryptSync(String(plain), salt, 64);
    const expected = Buffer.from(hex, 'hex');
    return actual.length === expected.length && crypto.timingSafeEqual(actual, expected);
  }
  return false;
}

// ---------------------------------------------------------------------------
// 2. Signed RBAC Tokens (owner | staff)
// ---------------------------------------------------------------------------
function signToken(payload) {
  const data = Buffer.from(JSON.stringify({ ...payload, exp: Date.now() + 12 * 3600 * 1000 })).toString('base64url');
  const sig = crypto.createHmac('sha256', JWT_SECRET).update(data).digest('base64url');
  return `${data}.${sig}`;
}

function verifyToken(token) {
  if (!token || !token.includes('.')) return null;
  const [data, sig] = token.split('.');
  const expected = crypto.createHmac('sha256', JWT_SECRET).update(data).digest('base64url');
  if (sig.length !== expected.length) return null;
  if (!crypto.timingSafeEqual(Buffer.from(sig), Buffer.from(expected))) return null;
  try {
    const obj = JSON.parse(Buffer.from(data, 'base64url').toString('utf8'));
    if (Date.now() > obj.exp) return null;
    return obj;
  } catch (_) {
    return null;
  }
}

function requireRole(...allowedRoles) {
  return (req, res, next) => {
    const auth = req.headers.authorization || '';
    const token = auth.startsWith('Bearer ') ? auth.slice(7) : '';
    const user = verifyToken(token);
    if (!user || !allowedRoles.includes(user.role)) {
      return res.status(401).json({ error: 'Unauthorized or insufficient role' });
    }
    req.user = user;
    next();
  };
}

// ---------------------------------------------------------------------------
// 3. Redis Cache with automatic fast in-memory fallback
// ---------------------------------------------------------------------------
const memCache = new Map();
let redisClient = null;
if (process.env.REDIS_URL && redisPkg) {
  redisClient = redisPkg.createClient({ url: process.env.REDIS_URL });
  redisClient.on('error', () => {});
  redisClient.connect().catch(() => { redisClient = null; });
}

async function cacheGet(key) {
  if (redisClient && redisClient.isOpen) {
    const v = await redisClient.get(key);
    return v ? JSON.parse(v) : null;
  }
  const hit = memCache.get(key);
  if (hit && Date.now() < hit.exp) return hit.val;
  return null;
}

async function cacheSet(key, val, ttlSec = 60) {
  if (redisClient && redisClient.isOpen) {
    await redisClient.setEx(key, ttlSec, JSON.stringify(val));
    return;
  }
  memCache.set(key, { val, exp: Date.now() + ttlSec * 1000 });
}

async function cacheInvalidate(key) {
  memCache.delete(key);
  if (redisClient && redisClient.isOpen) {
    await redisClient.del(key);
  }
}

// ---------------------------------------------------------------------------
// 4. Sliding-Window Rate Limiter
// ---------------------------------------------------------------------------
const rateBuckets = new Map();
function rateLimit(maxReq = 60, windowMs = 60000) {
  return (req, res, next) => {
    const key = req.ip || 'global';
    const now = Date.now();
    const list = (rateBuckets.get(key) || []).filter((t) => now - t < windowMs);
    if (list.length >= maxReq) {
      return res.status(429).json({ error: 'Too many requests — slow down.' });
    }
    list.push(now);
    rateBuckets.set(key, list);
    next();
  };
}

// ---------------------------------------------------------------------------
// 5. Circuit Breaker + Background Job Queue for Meta WhatsApp Cloud API
// ---------------------------------------------------------------------------
const breaker = {
  failures: 0,
  threshold: 3,
  openUntil: 0,
  cooldownMs: 60000,
  canCall() { return Date.now() >= this.openUntil; },
  ok() { this.failures = 0; this.openUntil = 0; },
  fail() {
    this.failures += 1;
    if (this.failures >= this.threshold) this.openUntil = Date.now() + this.cooldownMs;
  },
  status() { return Date.now() < this.openUntil ? 'OPEN' : this.failures > 0 ? 'HALF_OPEN' : 'CLOSED'; }
};

const sendQueue = [];
let queueBusy = false;

async function sendMetaWhatsApp(to, message, templateName = '') {
  if (!META_PHONE_NUMBER_ID || !META_ACCESS_TOKEN) {
    return { ok: false, error: 'META_PHONE_NUMBER_ID / META_ACCESS_TOKEN missing on server.' };
  }
  if (!breaker.canCall()) {
    return { ok: false, error: 'Circuit breaker OPEN — pausing Meta API calls briefly.' };
  }
  const cleanTo = String(to || '').replace(/\D/g, '');
  const fullTo = cleanTo.length === 10 ? `91${cleanTo}` : cleanTo;
  const tpl = (templateName || META_DEFAULT_TEMPLATE || '').trim();
  const body = tpl
    ? { messaging_product: 'whatsapp', to: fullTo, type: 'template', template: { name: tpl, language: { code: 'en' } } }
    : { messaging_product: 'whatsapp', to: fullTo, type: 'text', text: { body: message } };

  try {
    const res = await fetch(`https://graph.facebook.com/v21.0/${encodeURIComponent(META_PHONE_NUMBER_ID)}/messages`, {
      method: 'POST',
      headers: { Authorization: `Bearer ${META_ACCESS_TOKEN}`, 'Content-Type': 'application/json' },
      body: JSON.stringify(body)
    });
    const json = await res.json().catch(() => ({}));
    if (!res.ok) {
      breaker.fail();
      return { ok: false, error: json?.error?.message || `HTTP ${res.status}` };
    }
    breaker.ok();
    return { ok: true, id: json?.messages?.[0]?.id || '' };
  } catch (err) {
    breaker.fail();
    return { ok: false, error: err?.message || 'Meta API fetch failed' };
  }
}

async function drainQueue() {
  if (queueBusy) return;
  queueBusy = true;
  while (sendQueue.length > 0) {
    const job = sendQueue.shift();
    const res = await sendMetaWhatsApp(job.to, job.message, job.templateName);
    if (!res.ok && job.attempts < 2) {
      sendQueue.push({ ...job, attempts: job.attempts + 1 });
    }
    await new Promise((r) => setTimeout(r, 350)); // safe pacing
  }
  queueBusy = false;
}

// ---------------------------------------------------------------------------
// 6. Store, Automatic Backups & Rollback
// ---------------------------------------------------------------------------
function readStore() {
  try {
    return JSON.parse(fs.readFileSync(DATA_FILE, 'utf8'));
  } catch (_) {
    return { members: [], gymName: 'Sindagi Gym', sentLog: {} };
  }
}

function writeStore(next) {
  if (fs.existsSync(DATA_FILE)) {
    const snap = path.join(BACKUP_DIR, `backup-${Date.now()}.json`);
    fs.copyFileSync(DATA_FILE, snap);
    // Keep last 14 backups
    const files = fs.readdirSync(BACKUP_DIR).sort();
    while (files.length > 14) {
      fs.unlinkSync(path.join(BACKUP_DIR, files.shift()));
    }
  }
  fs.writeFileSync(DATA_FILE, JSON.stringify(next, null, 2));
  cacheInvalidate('summary');
}

function rollbackLatestBackup() {
  const files = fs.readdirSync(BACKUP_DIR).sort();
  if (!files.length) return { ok: false, error: 'No backups found.' };
  const latest = path.join(BACKUP_DIR, files[files.length - 1]);
  fs.copyFileSync(latest, DATA_FILE);
  cacheInvalidate('summary');
  return { ok: true, restored: files[files.length - 1] };
}

function queueDueAndExpiringReminders() {
  const store = readStore();
  const now = Date.now();
  const dayMs = 24 * 60 * 60 * 1000;
  let queued = 0;
  for (const m of store.members || []) {
    const due = Math.max(0, (Number(m.totalFee) || 0) - (Number(m.amountPaid) || 0));
    const daysLeft = Math.ceil(((Number(m.expiryDate) || 0) - now) / dayMs);
    if (due > 0 || daysLeft <= 7) {
      const msg = due > 0
        ? `Hi ${m.fullName}, Rs. ${due} is pending for your ${store.gymName} membership. Please pay at desk or via UPI.`
        : `Hi ${m.fullName}, your ${m.planName || 'gym'} plan at ${store.gymName} expires in ${Math.max(0, daysLeft)} day(s). Renew soon!`;
      sendQueue.push({ to: m.phone, message: msg, templateName: '', attempts: 0 });
      queued += 1;
    }
  }
  drainQueue();
  return queued;
}

// ---------------------------------------------------------------------------
// 7. Express App & Routes
// ---------------------------------------------------------------------------
const app = express();
app.use(express.json({ limit: '1mb' }));
app.use(rateLimit(90, 60000));
app.use((req, res, next) => {
  res.setHeader('Access-Control-Allow-Origin', ALLOWED_ORIGIN);
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type, Authorization');
  res.setHeader('Access-Control-Allow-Methods', 'GET, POST, OPTIONS');
  if (req.method === 'OPTIONS') return res.sendStatus(204);
  next();
});

// WhatsApp Webhook Verification
app.get('/webhook', (req, res) => {
  const mode = req.query['hub.mode'];
  const token = req.query['hub.verify_token'];
  const challenge = req.query['hub.challenge'];

  if (mode === 'subscribe' && token === VERIFY_TOKEN && VERIFY_TOKEN) {
    return res.status(200).send(challenge);
  }

  return res.sendStatus(403);
});
// WhatsApp Incoming Messages Webhook
app.post('/webhook', (req, res) => {
  const body = req.body;

  if (body.object === 'whatsapp_business_account') {
    console.log('[WHATSAPP WEBHOOK]', JSON.stringify(body));
    return res.sendStatus(200);
  }

  return res.sendStatus(404);
});

// Load balancer health probe
app.get('/health', (_req, res) => {
  res.json({
    ok: true,
    cache: redisClient?.isOpen ? 'redis' : 'memory',
    whatsappConfigured: !!(META_PHONE_NUMBER_ID && META_ACCESS_TOKEN),
    circuitBreaker: breaker.status(),
    queueLength: sendQueue.length
  });
});

let ownerHash = '';
let staffHash = '';

app.post('/api/auth/login', async (req, res) => {
  const { role, password } = req.body || {};
  const target = role === 'owner' ? ownerHash : role === 'staff' ? staffHash : '';
  if (!target || !(await verifyPassword(password || '', target))) {
    return res.status(401).json({ error: 'Invalid credentials' });
  }
  res.json({ token: signToken({ role }), role });
});

app.get('/api/summary', async (_req, res) => {
  const cached = await cacheGet('summary');
  if (cached) return res.json({ cached: true, ...cached });
  const store = readStore();
  const payload = { gymName: store.gymName, memberCount: (store.members || []).length };
  await cacheSet('summary', payload, 60);
  res.json({ cached: false, ...payload });
});

// Direct send endpoint used by GymChief Web/Android proxy (keeps API keys strictly on server!)
app.post('/api/whatsapp/send', rateLimit(20, 60000), async (req, res) => {
  const { to, message, templateName } = req.body || {};
  if (!to || !message) return res.status(400).json({ error: 'Missing to or message' });
  const result = await sendMetaWhatsApp(to, message, templateName);
  res.status(result.ok ? 200 : 502).json(result);
});

// Sync members from app/web so daily automatic cron job knows who to remind
app.post('/api/sync/members', requireRole('owner'), (req, res) => {
  const { gymName, members } = req.body || {};
  if (!Array.isArray(members)) return res.status(400).json({ error: 'members must be an array' });
  writeStore({ ...readStore(), gymName: gymName || 'GymChief', members });
  res.json({ ok: true, count: members.length });
});

app.post('/api/whatsapp/run-reminders', requireRole('owner', 'staff'), (_req, res) => {
  const queued = queueDueAndExpiringReminders();
  res.json({ ok: true, queued });
});

app.post('/api/backup/rollback', requireRole('owner'), (_req, res) => {
  const result = rollbackLatestBackup();
  res.status(result.ok ? 200 : 404).json(result);
});

// Daily automatic reminder cron (runs at 09:00 server time by default)
const hour = Number(process.env.AUTO_REMINDER_HOUR ?? 9);
const minute = Number(process.env.AUTO_REMINDER_MINUTE ?? 0);
if (cron) {
  cron.schedule(`${minute} ${hour} * * *`, () => {
    const count = queueDueAndExpiringReminders();
    console.log(`[AUTO-CRON] Queued ${count} WhatsApp reminders`);
  });
} else {
  setInterval(() => {
    const now = new Date();
    if (now.getHours() === hour && now.getMinutes() === minute) {
      queueDueAndExpiringReminders();
    }
  }, 60000);
}

(async () => {
  ownerHash = await hashPassword(process.env.OWNER_PASSWORD || 'owner1234');
  staffHash = await hashPassword(process.env.STAFF_PASSWORD || 'staff1234');
  app.listen(PORT, () => {
    console.log(`GymChief WhatsApp server running on :${PORT} (hash: ${argon2 ? 'argon2id' : 'scrypt'})`);
  });
})();
