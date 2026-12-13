// Keeps a copy of everything the app loads, so that it also starts without a network.
const CACHE = 'partygames-v1';

self.addEventListener('install', () => self.skipWaiting());
self.addEventListener('activate', event => event.waitUntil(self.clients.claim()));

// Files named after their content never change; everything else is asked for first, so an update shows at
// once, and the copy is only used when the server cannot be reached.
const NAMED_BY_CONTENT = /\/[0-9a-f]{16,}\.wasm$/;
// The app draws its emoji with pieces of a font it fetches from here as it needs them; they never change.
const FONTS = 'https://fonts.gstatic.com';

async function answer(request) {
    const cache = await caches.open(CACHE);
    // Every page of the app (/, /tv, ?room=…) is the same file.
    const key = request.mode === 'navigate' ? '/' : request;
    const url = new URL(request.url);
    if (url.origin === FONTS || NAMED_BY_CONTENT.test(url.pathname)) {
        const kept = await cache.match(key);
        if (kept) return kept;
    }
    try {
        const fresh = await fetch(request);
        if (fresh.ok) await cache.put(key, fresh.clone());
        return fresh;
    } catch (offline) {
        const kept = await cache.match(key);
        if (kept) return kept;
        throw offline;
    }
}

self.addEventListener('fetch', event => {
    const url = new URL(event.request.url);
    const ours = url.origin === self.location.origin && url.pathname !== '/health';
    if (event.request.method !== 'GET' || !(ours || url.origin === FONTS)) return;
    event.respondWith(answer(event.request));
});

// What the page loaded before this worker took over: it names the files, and they are fetched into the copy.
// Big files of earlier versions are dropped.
self.addEventListener('message', event => {
    event.waitUntil(caches.open(CACHE).then(async cache => {
        const wanted = event.data.filter(path => path !== '/health');
        for (const path of wanted) {
            if (!await cache.match(path)) await cache.add(path).catch(() => {});
        }
        const programs = wanted.filter(path => NAMED_BY_CONTENT.test(path));
        if (!programs.length) return;
        for (const request of await cache.keys()) {
            const path = new URL(request.url).pathname;
            if (NAMED_BY_CONTENT.test(path) && !programs.includes(path)) await cache.delete(request);
        }
    }));
});
