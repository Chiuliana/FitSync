/**
 * Registers the service worker that makes FitSync installable as a PWA (`public/sw.js`). It waits for the page to
 * load, so the registration does not slow down the first screen. Browsers without service workers simply get the
 * web app. The worker does not cache anything: offline use is NFR-06, Phase 2.
 */
export function registerServiceWorker(nav: Pick<Navigator, 'serviceWorker'> | object, target: Window = window): boolean {
  if (!('serviceWorker' in nav) || !nav.serviceWorker) {
    return false
  }
  const container = nav.serviceWorker
  target.addEventListener('load', () => {
    container.register('/sw.js', { scope: '/' }).catch((error: unknown) => {
      console.warn('FitSync could not register its service worker', error)
    })
  })
  return true
}
