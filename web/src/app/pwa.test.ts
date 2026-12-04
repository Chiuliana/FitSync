import { describe, expect, it, vi } from 'vitest'
import manifestText from '../../public/manifest.webmanifest?raw'
import worker from '../../public/sw.js?raw'
import { registerServiceWorker } from './registerServiceWorker'

/** The files in public/icons, as "/icons/<name>". */
const ICONS = Object.keys(import.meta.glob('../../public/icons/*')).map((path) => path.replace('../../public', ''))

describe('the installable app', () => {
  it('has a manifest a browser accepts for installing: name, standalone, start page and icons that exist', () => {
    const manifest = JSON.parse(manifestText)

    expect(manifest).toMatchObject({ name: 'FitSync', display: 'standalone', start_url: '/', theme_color: '#0F1012' })
    const sizes = manifest.icons.map((icon: { sizes: string }) => icon.sizes)
    expect(sizes).toEqual(expect.arrayContaining(['192x192', '512x512']))
    expect(manifest.icons.some((icon: { purpose: string }) => icon.purpose === 'maskable')).toBe(true)
    for (const icon of manifest.icons) {
      expect(ICONS).toContain(icon.src)
    }
  })

  it('registers the service worker once the page has loaded', async () => {
    const register = vi.fn().mockResolvedValue({})
    const page = new EventTarget() as Window

    expect(registerServiceWorker({ serviceWorker: { register } }, page)).toBe(true)
    expect(register).not.toHaveBeenCalled()
    page.dispatchEvent(new Event('load'))

    expect(register).toHaveBeenCalledWith('/sw.js', { scope: '/' })
  })

  it('leaves browsers without service workers alone', () => {
    expect(registerServiceWorker({}, new EventTarget() as Window)).toBe(false)
  })

  it('has a service worker that caches nothing yet (offline use is Phase 2, NFR-06)', () => {
    expect(worker).not.toMatch(/addEventListener\('fetch'/)
  })
})
