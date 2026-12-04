import { useCallback, useEffect, useState } from 'react'
import { post, request } from './api/http'
import { t } from './i18n'

/**
 * Daily notification status on this device:
 * - on: subscribed, notifications arrive
 * - off: permission can be requested
 * - denied: the user blocked the permission; it can only be enabled in browser settings
 * - needsInstall: on iPhone/iPad the app must be added to the home screen for notifications
 * - unavailable: the browser does not support it, there is no service worker (dev server) or push is off on the server
 */
export type PushState = 'on' | 'off' | 'denied' | 'needsInstall' | 'unavailable'

interface PushConfig {
  publicKey: string | null
}

const isIos = () => /iPhone|iPad|iPod/.test(navigator.userAgent) || (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1)
const isStandalone = () =>
  window.matchMedia('(display-mode: standalone)').matches || (navigator as { standalone?: boolean }).standalone === true

async function registration(): Promise<ServiceWorkerRegistration | undefined> {
  if (!('serviceWorker' in navigator)) return undefined
  return navigator.serviceWorker.getRegistration()
}

let config: Promise<PushConfig> | null = null
const serverConfig = () => (config ??= request<PushConfig>('/push/config').catch((e) => {
  config = null
  throw e
}))

/** Base64 is written in blocks of 4 characters, padded with '='. */
const BASE64_BLOCK = 4
const PADDING = '='

function keyBytes(base64url: string): Uint8Array {
  const base64 = (base64url + PADDING.repeat((BASE64_BLOCK - (base64url.length % BASE64_BLOCK)) % BASE64_BLOCK))
    .replace(/-/g, '+')
    .replace(/_/g, '/')
  return Uint8Array.from(atob(base64), (c) => c.charCodeAt(0))
}

function sameKey(subscription: PushSubscription, publicKey: string): boolean {
  const current = subscription.options.applicationServerKey
  if (!current) return false
  const a = new Uint8Array(current)
  const b = keyBytes(publicKey)
  return a.length === b.length && a.every((v, i) => v === b[i])
}

/** So the button does not wait forever when the browser cannot reach its push service (e.g. network limits). */
const SUBSCRIBE_TIMEOUT_MS = 20_000

function withTimeout<T>(promise: Promise<T>, ms: number): Promise<T> {
  return new Promise((resolve, reject) => {
    const timer = setTimeout(() => reject(new Error('timeout')), ms)
    promise.then(resolve, reject).finally(() => clearTimeout(timer))
  })
}

async function save(subscription: PushSubscription) {
  const json = subscription.toJSON()
  await post<void>('/push-subscriptions', { endpoint: json.endpoint, p256dh: json.keys?.p256dh, auth: json.keys?.auth })
}

async function currentState(): Promise<PushState> {
  if (isIos() && !isStandalone()) return 'needsInstall'
  if (!('PushManager' in window) || !('Notification' in window)) return 'unavailable'
  const reg = await registration()
  if (!reg) return 'unavailable'
  const { publicKey } = await serverConfig()
  if (!publicKey) return 'unavailable'
  if (Notification.permission === 'denied') return 'denied'
  const sub = await reg.pushManager.getSubscription()
  return sub && Notification.permission === 'granted' && sameKey(sub, publicKey) ? 'on' : 'off'
}

/** Asks for permission and subscribes this device. Must be called from a user click (browsers only ask then). */
async function enable(): Promise<PushState> {
  const reg = await registration()
  const { publicKey } = await serverConfig()
  if (!reg || !publicKey) return 'unavailable'
  const permission = await Notification.requestPermission()
  if (permission !== 'granted') return permission === 'denied' ? 'denied' : 'off'

  let sub = await reg.pushManager.getSubscription()
  if (sub && !sameKey(sub, publicKey)) {
    // The server's key changed: the old subscription no longer works
    await sub.unsubscribe()
    sub = null
  }
  sub ??= await withTimeout(
    reg.pushManager.subscribe({ userVisibleOnly: true, applicationServerKey: keyBytes(publicKey) }),
    SUBSCRIBE_TIMEOUT_MS,
  )
  await save(sub)
  return 'on'
}

/**
 * On sign-in: if the device is already subscribed, links the subscription to this account. If another account
 * signed in on the same browser, notifications now belong to the new account.
 */
export async function resyncPush(): Promise<void> {
  try {
    if ((await currentState()) !== 'on') return
    const sub = await (await registration())?.pushManager.getSubscription()
    if (sub) await save(sub)
  } catch {
    // The app works without notifications too
  }
}

/** On sign-out: this device stops receiving notifications. Called before the session ends. */
export async function forgetPush(): Promise<void> {
  try {
    const sub = await (await registration())?.pushManager.getSubscription()
    if (!sub) return
    await request<void>('/push-subscriptions', { method: 'DELETE', body: JSON.stringify({ endpoint: sub.endpoint }) })
    await sub.unsubscribe()
  } catch {
    // Even if the server cannot delete it, the push service reports the subscription invalid on the next send
  }
}

/** For screens: loads the state, `enable` asks for permission. */
export function usePush() {
  const [state, setState] = useState<PushState | null>(null)
  const [pending, setPending] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    let cancelled = false
    currentState()
      .then((s) => !cancelled && setState(s))
      .catch(() => !cancelled && setState('unavailable'))
    return () => {
      cancelled = true
    }
  }, [])

  const turnOn = useCallback(async () => {
    setPending(true)
    setError(null)
    try {
      setState(await enable())
    } catch {
      setError(t.push.failed)
    } finally {
      setPending(false)
    }
  }, [])

  return { state, pending, error, turnOn }
}
