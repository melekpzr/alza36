import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import { VitePWA } from 'vite-plugin-pwa'
import { viteSingleFile } from 'vite-plugin-singlefile'

// İki mod:
//  - normal: gerçek backend'e konuşur (/api, geliştirmede localhost:8080'e yönlenir), PWA olarak kurulur
//  - demo:   tarayıcı içinde örnek sorularla çalışır, tek bir HTML dosyası üretir (backend gerekmez)
export default defineConfig(({ mode }) => {
  const demo = mode === 'demo'
  return {
    plugins: [
      react(),
      demo
        ? viteSingleFile()
        : VitePWA({
            strategies: 'injectManifest',
            srcDir: 'src',
            filename: 'sw.ts',
            registerType: 'autoUpdate',
            injectManifest: { globPatterns: ['**/*.{js,css,html,svg,png,woff2}'] },
            manifest: {
              name: 'Hatırla',
              short_name: 'Hatırla',
              description: 'Her sabah birkaç soru, unuttuğun ne varsa geri gelsin.',
              lang: 'tr',
              start_url: '/',
              display: 'standalone',
              background_color: '#eef1f6',
              theme_color: '#1f2a44',
              icons: [
                { src: 'icon-192.png', sizes: '192x192', type: 'image/png' },
                { src: 'icon-512.png', sizes: '512x512', type: 'image/png' },
                { src: 'icon-512.png', sizes: '512x512', type: 'image/png', purpose: 'maskable' },
              ],
            },
          }),
    ],
    server: {
      proxy: { '/api': 'http://localhost:8080' },
    },
    build: { outDir: demo ? 'dist-demo' : 'dist' },
  }
})
