(function (global) {
  'use strict';

  const SNAPSHOT_KEY = 'gymchief_auto_snapshots_v1';
  const MAX_SNAPSHOTS = 5;

  // 1. In-memory memoized cache (client-side equivalent of Redis caching)
  class FastCache {
    constructor() {
      this.map = new Map();
      this.version = 0;
    }
    invalidate() {
      this.version += 1;
      this.map.clear();
    }
    remember(key, computeFn) {
      const fullKey = `${this.version}:${key}`;
      if (this.map.has(fullKey)) return this.map.get(fullKey);
      const val = computeFn();
      this.map.set(fullKey, val);
      return val;
    }
  }

  // 2. Debounce helper so search boxes never thrash on every keystroke
  function debounce(fn, delayMs = 150) {
    let t = null;
    return function debounced(...args) {
      clearTimeout(t);
      t = setTimeout(() => fn.apply(this, args), delayMs);
    };
  }

  // 3. Sliding-window rate limiter (protects WhatsApp API & rapid clicks)
  class RateLimiter {
    constructor(maxCalls = 10, windowMs = 60000) {
      this.maxCalls = maxCalls;
      this.windowMs = windowMs;
      this.timestamps = [];
    }
    allow() {
      const now = Date.now();
      this.timestamps = this.timestamps.filter((t) => now - t < this.windowMs);
      if (this.timestamps.length >= this.maxCalls) {
        const waitSec = Math.ceil((this.windowMs - (now - this.timestamps[0])) / 1000);
        return { ok: false, waitSec };
      }
      this.timestamps.push(now);
      return { ok: true, waitSec: 0 };
    }
  }

  // 4. Circuit breaker (stops hammering external API after repeated failures)
  class CircuitBreaker {
    constructor(failureThreshold = 3, cooldownMs = 60000) {
      this.failureThreshold = failureThreshold;
      this.cooldownMs = cooldownMs;
      this.failures = 0;
      this.openUntil = 0;
    }
    canRequest() {
      if (Date.now() < this.openUntil) {
        return { ok: false, retrySec: Math.ceil((this.openUntil - Date.now()) / 1000) };
      }
      return { ok: true, retrySec: 0 };
    }
    recordSuccess() {
      this.failures = 0;
      this.openUntil = 0;
    }
    recordFailure() {
      this.failures += 1;
      if (this.failures >= this.failureThreshold) {
        this.openUntil = Date.now() + this.cooldownMs;
      }
    }
    status() {
      if (Date.now() < this.openUntil) return 'OPEN';
      if (this.failures > 0) return 'HALF_OPEN';
      return 'CLOSED';
    }
  }

  // 5. Async background job queue (keeps UI at 60fps during bulk work)
  class AsyncQueue {
    constructor() {
      this.running = false;
      this.jobs = [];
    }
    enqueue(fn) {
      return new Promise((resolve, reject) => {
        this.jobs.push({ fn, resolve, reject });
        this._drain();
      });
    }
    async _drain() {
      if (this.running) return;
      this.running = true;
      while (this.jobs.length > 0) {
        const job = this.jobs.shift();
        try {
          const res = await job.fn();
          job.resolve(res);
        } catch (err) {
          job.reject(err);
        }
        // Yield a frame so taps & scroll stay instant
        await new Promise((r) => setTimeout(r, 0));
      }
      this.running = false;
    }
  }

  // 6. Auto rolling backup snapshots & rollback
  function readSnapshots() {
    try {
      const raw = localStorage.getItem(SNAPSHOT_KEY);
      const arr = raw ? JSON.parse(raw) : [];
      return Array.isArray(arr) ? arr : [];
    } catch (_) {
      return [];
    }
  }

  function saveSnapshot(state, reason = 'auto') {
    try {
      const snaps = readSnapshots();
      // Keep lightweight snapshot (omit large QR base64 dataUrl if huge)
      const clone = JSON.parse(JSON.stringify(state));
      if (clone.profile && clone.profile.qrDataUrl && clone.profile.qrDataUrl.length > 80000) {
        clone.profile.qrDataUrl = '';
      }
      snaps.unshift({
        id: `snap_${Date.now()}`,
        ts: Date.now(),
        reason,
        memberCount: (clone.members || []).length,
        data: clone
      });
      localStorage.setItem(SNAPSHOT_KEY, JSON.stringify(snaps.slice(0, MAX_SNAPSHOTS)));
    } catch (_) {
      // Ignore quota issues silently
    }
  }

  function getLatestSnapshot(skipFirst = false) {
    const snaps = readSnapshots();
    return skipFirst ? snaps[1] || snaps[0] || null : snaps[0] || null;
  }

  // 7. Salted PBKDF2-SHA256 hashing via Web Crypto API (client-side safe PIN hash)
  // Note: True Argon2id belongs on the backend server (see /backend/whatsapp-server/).
  function bytesToB64(bytes) {
    let bin = '';
    for (let i = 0; i < bytes.length; i++) bin += String.fromCharCode(bytes[i]);
    return btoa(bin);
  }

  function b64ToBytes(b64) {
    const bin = atob(b64);
    const out = new Uint8Array(bin.length);
    for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
    return out;
  }

  async function hashSecret(raw, existingSaltB64 = null) {
    const clean = String(raw || '').trim();
    if (!global.crypto || !global.crypto.subtle) {
      // Minimal deterministic fallback for insecure non-HTTPS test views
      return { salt: existingSaltB64 || 'local', hash: `fallback_${clean.length}_${btoa(clean)}` };
    }
    const salt = existingSaltB64
      ? b64ToBytes(existingSaltB64)
      : global.crypto.getRandomValues(new Uint8Array(16));
    const enc = new TextEncoder().encode(clean);
    const key = await global.crypto.subtle.importKey('raw', enc, { name: 'PBKDF2' }, false, ['deriveBits']);
    const bits = await global.crypto.subtle.deriveBits(
      { name: 'PBKDF2', salt, iterations: 100000, hash: 'SHA-256' },
      key,
      256
    );
    return { salt: bytesToB64(salt), hash: bytesToB64(new Uint8Array(bits)) };
  }

  async function verifySecret(raw, saltB64, expectedHashB64) {
    if (!saltB64 || !expectedHashB64) return false;
    const { hash } = await hashSecret(raw, saltB64);
    // Constant-time string comparison
    if (hash.length !== expectedHashB64.length) return false;
    let diff = 0;
    for (let i = 0; i < hash.length; i++) diff |= hash.charCodeAt(i) ^ expectedHashB64.charCodeAt(i);
    return diff === 0;
  }

  // 8. Skeleton loader markup generator
  function skeletonCards(count = 3) {
    let out = '<div class="list-stack" aria-busy="true" aria-label="Loading">';
    for (let i = 0; i < count; i++) {
      out += `
        <div class="skel-card">
          <div class="skel-avatar shimmer"></div>
          <div style="flex:1">
            <div class="skel-line shimmer" style="width:62%"></div>
            <div class="skel-line shimmer" style="width:38%;margin-top:8px"></div>
          </div>
        </div>
      `;
    }
    out += '</div>';
    return out;
  }

  global.GC_PERF = {
    FastCache,
    debounce,
    RateLimiter,
    CircuitBreaker,
    AsyncQueue,
    readSnapshots,
    saveSnapshot,
    getLatestSnapshot,
    hashSecret,
    verifySecret,
    skeletonCards
  };
})(window);
