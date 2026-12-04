import { defineConfig, loadEnv, type Plugin } from 'vite'
import react from '@vitejs/plugin-react'
import { VitePWA } from 'vite-plugin-pwa'
import { viteSingleFile } from 'vite-plugin-singlefile'
import { tr } from './src/i18n/tr'

const DEFAULT_API = 'http://localhost:8080'
const ENV_PREFIX = 'ALZA36_'
const THEME_COLOR = '#1f2a44'
const BACKGROUND_COLOR = '#faf4ea'

/** Fills index.html's placeholders from the translation file, so the page title and language are not hard-coded. */
const htmlTexts: Plugin = {
  name: 'alza36-html-texts',
  transformIndexHtml: (html) => html.replaceAll('%APP_NAME%', tr.app.name).replaceAll('%APP_LANG%', tr.language),
}

// Two modes:
//  - normal: talks to the real backend (/api, proxied to localhost:8080 in development), installable as a PWA
//  - demo:   runs in the browser with sample questions, builds a single HTML file (no backend needed)
export default defineConfig(({ mode }) => {
  const demo = mode === 'demo'
  // In development /api requests go here; for a backend on another port: ALZA36_API=http://localhost:8081 npm run dev
  const api = loadEnv(mode, '.', ENV_PREFIX).ALZA36_API || DEFAULT_API
  return {
    plugins: [
      react(),
      htmlTexts,
      demo
        ? viteSingleFile()
        : VitePWA({
            strategies: 'injectManifest',
            srcDir: 'src',
            filename: 'sw.ts',
            registerType: 'autoUpdate',
            injectManifest: { globPatterns: ['**/*.{js,css,html,svg,png,woff2}'] },
            manifest: {
              name: tr.app.name,
              short_name: tr.app.name,
              description: tr.manifest.description,
              lang: tr.language,
              start_url: '/',
              display: 'standalone',
              background_color: BACKGROUND_COLOR,
              theme_color: THEME_COLOR,
              icons: [
                { src: 'icon-192.png', sizes: '192x192', type: 'image/png' },
                { src: 'icon-512.png', sizes: '512x512', type: 'image/png' },
                { src: 'icon-maskable-512.png', sizes: '512x512', type: 'image/png', purpose: 'maskable' },
              ],
            },
          }),
    ],
    server: {
      proxy: { '/api': api },
    },
    build: { outDir: demo ? 'dist-demo' : 'dist' },
  }
})
