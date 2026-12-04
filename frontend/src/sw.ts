/// <reference lib="webworker" />
import { cleanupOutdatedCaches, precacheAndRoute } from 'workbox-precaching'
import { t } from './i18n'

declare const self: ServiceWorkerGlobalScope

const HOME = '/'
const FALLBACK_TAG = 'daily'
const ICON = '/icon-192.png'

// Cache the app files so it opens instantly from the home screen.
precacheAndRoute(self.__WB_MANIFEST)
cleanupOutdatedCaches()

// Activate a new version without waiting and take over open tabs at once (vite.config: registerType 'autoUpdate').
// Otherwise fixes would only apply once all tabs are closed, and pushes would be handled by the old version.
self.addEventListener('install', () => void self.skipWaiting())
self.addEventListener('activate', (event) => event.waitUntil(self.clients.claim()))

// One morning notification per field. Same shape as the backend's PushMessage record.
interface PushPayload {
  title: string
  body: string
  url: string
  /** One tag per field: a new notification of the same field replaces the old one, two fields do not replace each other. */
  tag: string
}

// Missing from the TypeScript DOM types but supported by Chrome: re-alerts a notification arriving with the same tag.
interface AlertingNotificationOptions extends NotificationOptions {
  renotify?: boolean
}

/** The backend sends JSON; non-JSON content (e.g. DevTools' "Push" test) is shown as a notification too. */
function payloadOf(data: PushMessageData | null): PushPayload {
  const fallback: PushPayload = { title: t.app.name, body: t.push.fallbackBody, url: HOME, tag: FALLBACK_TAG }
  if (!data) return fallback
  try {
    return data.json()
  } catch {
    return { ...fallback, body: data.text() }
  }
}

self.addEventListener('push', (event) => {
  const data = payloadOf(event.data)
  const options: AlertingNotificationOptions = {
    body: data.body,
    icon: ICON,
    badge: ICON,
    tag: data.tag,
    // A notification with the same tag replaces the old one; without renotify that would be silent (no banner/sound).
    renotify: true,
    data: { url: data.url },
  }
  event.waitUntil(self.registration.showNotification(data.title, options))
})

// On notification click: focus the app if it is open, otherwise open it.
self.addEventListener('notificationclick', (event) => {
  event.notification.close()
  const url = new URL(event.notification.data?.url ?? HOME, self.location.origin).href
  event.waitUntil(
    self.clients.matchAll({ type: 'window', includeUncontrolled: true }).then((windows) => {
      const open = windows.find((w) => w.url.startsWith(self.location.origin))
      return open ? open.focus().then((w) => w.navigate(url)) : self.clients.openWindow(url)
    }),
  )
})
