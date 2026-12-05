import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { App } from './App'
import { finishGoogleRedirect } from './api/auth'
import './fonts.css'
import './styles.css'
import { applyStoredTheme } from './theme'

applyStoredTheme()
finishGoogleRedirect()

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <App />
  </StrictMode>,
)

// PWA: register the service worker only in the real mode (the demo is a single file and is not installed).
if (import.meta.env.VITE_DEMO !== 'true') {
  void import('virtual:pwa-register').then(({ registerSW }) => registerSW({ immediate: true }))
}
