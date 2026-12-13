// Offline use. Browsers only allow it on secure pages (https, or this computer itself).
if (navigator.serviceWorker && window.isSecureContext) {
    navigator.serviceWorker.register('/sw.js');
    const keep = () => navigator.serviceWorker.ready.then(registration => {
        const loaded = performance.getEntriesByType('resource')
            .map(entry => new URL(entry.name))
            .filter(url => url.origin === location.origin)
            .map(url => url.pathname);
        registration.active.postMessage([...new Set(['/', '/web.js', ...loaded])]);
    });
    // Once the app has had time to fetch its decks, and again for whatever came late.
    window.addEventListener('load', () => { setTimeout(keep, 4000); setTimeout(keep, 20000); });
}
