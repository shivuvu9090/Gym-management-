const CACHE_NAME = 'gymchief-pwa-v10';
const ASSETS = [
  './',
  './index.html',
  './styles.css?v=10',
  './core-perf.js?v=10',
  './data.js?v=10',
  './modals-more.js?v=10',
  './app.js?v=10',
  './manifest.webmanifest?v=10',
  './icon-192.png',
  './icon-512.png',
  './apple-touch-icon.png',
  './bodybuilder-banner.jpg?v=10',
  './GymChief_Demo_Brochure.pdf'
];

self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => cache.addAll(ASSETS)).then(() => self.skipWaiting())
  );
});

self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then((keys) =>
      Promise.all(keys.filter((k) => k !== CACHE_NAME).map((k) => caches.delete(k)))
    ).then(() => self.clients.claim())
  );
});

self.addEventListener('fetch', (event) => {
  if (event.request.method !== 'GET') return;
  const req = event.request;
  const url = new URL(req.url);
  if (url.origin !== self.location.origin) return;

  const isCode = req.mode === 'navigate' || /\.(html|css|js|webmanifest)(\?|$)/i.test(url.pathname + url.search);
  if (isCode) {
    // Always bypass HTTP cache for HTML/CSS/JS so updates appear instantly online
    event.respondWith(
      fetch(req, { cache: 'no-store' }).then((res) => {
        if (res && res.status === 200 && res.type === 'basic') {
          const clone = res.clone();
          caches.open(CACHE_NAME).then((cache) => cache.put(req, clone));
        }
        return res;
      }).catch(() => caches.match(req).then((c) => c || caches.match('./index.html')))
    );
    return;
  }

  // Cache-first for images, icons & PDFs (instant zero-lag loads)
  event.respondWith(
    caches.match(req).then((cached) => {
      if (cached) return cached;
      return fetch(req).then((res) => {
        if (res && res.status === 200 && res.type === 'basic') {
          const clone = res.clone();
          caches.open(CACHE_NAME).then((cache) => cache.put(req, clone));
        }
        return res;
      });
    })
  );
});
