// FitSync service worker: the minimum an installable PWA needs. It takes control at once and handles no requests,
// so every request still goes to the network. Offline logging with sync on reconnect is NFR-06, a Phase 2
// requirement: that is when this file gets a fetch handler and a cache.
self.addEventListener('install', () => self.skipWaiting())
self.addEventListener('activate', (event) => event.waitUntil(self.clients.claim()))
