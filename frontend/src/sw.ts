/// <reference lib="webworker" />
import { cleanupOutdatedCaches, precacheAndRoute } from 'workbox-precaching'

declare const self: ServiceWorkerGlobalScope

// Uygulama dosyalarını önbelleğe al: ana ekrandan açınca anında yüklensin.
precacheAndRoute(self.__WB_MANIFEST)
cleanupOutdatedCaches()

// Alan başına sabah bildirimi. Backend'deki PushMessage kaydıyla aynı biçim.
interface PushPayload {
  title: string
  body: string
  url: string
  /** Alan başına ayrı etiket: aynı alanın yeni bildirimi eskisinin yerini alır, iki alan birbirini silmez. */
  tag: string
}

self.addEventListener('push', (event) => {
  const data: PushPayload = event.data?.json() ?? { title: 'Hatırla', body: 'Günün soruları hazır.', url: '/', tag: 'daily' }
  event.waitUntil(
    self.registration.showNotification(data.title, {
      body: data.body,
      icon: '/icon-192.png',
      badge: '/icon-192.png',
      tag: data.tag,
      data: { url: data.url },
    }),
  )
})

// Bildirime tıklayınca: uygulama açıksa ona geç, değilse aç.
self.addEventListener('notificationclick', (event) => {
  event.notification.close()
  const url = new URL(event.notification.data?.url ?? '/', self.location.origin).href
  event.waitUntil(
    self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then((windows) => {
      const open = windows.find((w) => w.url.startsWith(self.location.origin))
      return open ? open.focus().then((w) => w.navigate(url)) : self.clients.openWindow(url)
    }),
  )
})
