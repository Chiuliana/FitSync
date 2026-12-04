import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { App } from './app/App'
import { Providers } from './app/Providers'
import { registerServiceWorker } from './app/registerServiceWorker'
import './index.css'

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <Providers>
      <App />
    </Providers>
  </StrictMode>,
)

// Only the built app: in development a service worker would get in the way of Vite's reloading.
if (import.meta.env.PROD) {
  registerServiceWorker(navigator)
}
