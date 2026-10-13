import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { App } from './App'
import './styles.css'

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <App />
  </StrictMode>,
)

// PWA: service worker'ı yalnızca gerçek modda kaydet (demo tek dosya, kurulmaz).
if (import.meta.env.VITE_DEMO !== 'true') {
  void import('virtual:pwa-register').then(({ registerSW }) => registerSW({ immediate: true }))
}
