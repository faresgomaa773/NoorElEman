/* نور الإيمان — service worker
 * Aim: the pages a visitor already opened keep working without a connection.
 * Rules kept deliberately simple so a bad deploy cannot trap anyone:
 *   - navigations are network first, the cache is only a fallback
 *   - hashed /assets/ files are cache first (their name changes when they change)
 *   - API and font hosts are never touched
 */
const VERSION = "v1";
const PAGE_CACHE = `noor-pages-${VERSION}`;
const ASSET_CACHE = `noor-assets-${VERSION}`;
const OFFLINE_URL = "/offline.html";
const NETWORK_TIMEOUT_MS = 4000;
const MAX_PAGES = 60;

self.addEventListener("install", (event) => {
  event.waitUntil(
    caches
      .open(PAGE_CACHE)
      .then((cache) => cache.add(new Request(OFFLINE_URL, { cache: "reload" })))
      .then(() => self.skipWaiting())
  );
});

self.addEventListener("activate", (event) => {
  event.waitUntil(
    caches
      .keys()
      .then((keys) =>
        Promise.all(
          keys
            .filter((key) => key.startsWith("noor-") && key !== PAGE_CACHE && key !== ASSET_CACHE)
            .map((key) => caches.delete(key))
        )
      )
      .then(() => self.clients.claim())
  );
});

async function trimCache(name, max) {
  const cache = await caches.open(name);
  const keys = await cache.keys();
  if (keys.length <= max) return;
  await Promise.all(keys.slice(0, keys.length - max).map((key) => cache.delete(key)));
}

async function networkFirstPage(request) {
  const cache = await caches.open(PAGE_CACHE);
  try {
    const response = await Promise.race([
      fetch(request),
      new Promise((_, reject) => setTimeout(() => reject(new Error("timeout")), NETWORK_TIMEOUT_MS)),
    ]);
    if (response && response.ok) {
      cache.put(request, response.clone()).then(() => trimCache(PAGE_CACHE, MAX_PAGES));
      return response;
    }
    throw new Error("bad response");
  } catch {
    const cached = await cache.match(request);
    if (cached) return cached;
    return (await cache.match(OFFLINE_URL)) ?? Response.error();
  }
}

async function cacheFirstAsset(request) {
  const cache = await caches.open(ASSET_CACHE);
  const cached = await cache.match(request);
  if (cached) return cached;
  const response = await fetch(request);
  if (response.ok) cache.put(request, response.clone());
  return response;
}

self.addEventListener("fetch", (event) => {
  const { request } = event;
  if (request.method !== "GET") return;

  const url = new URL(request.url);
  if (url.origin !== self.location.origin) return;

  if (url.pathname.startsWith("/assets/")) {
    event.respondWith(cacheFirstAsset(request));
    return;
  }

  if (request.mode === "navigate") {
    event.respondWith(networkFirstPage(request));
  }
});
