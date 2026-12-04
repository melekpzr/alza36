import { useSyncExternalStore } from 'react'

/** A signed-in user. The backend's Account record. */
export interface Account {
  id: string
  email: string
  displayName: string | null
}

/** The session issued by the backend at sign-in: the token goes with every request as "Authorization: Bearer". */
export interface Session {
  token: string
  account: Account
}

const KEY = 'alza36.session'
const listeners = new Set<() => void>()

// With browser storage off (private window etc.) the session only lives while the page is open.
function read(): Session | null {
  try {
    const raw = localStorage.getItem(KEY)
    return raw ? (JSON.parse(raw) as Session) : null
  } catch {
    return null
  }
}

function write(value: Session | null) {
  try {
    if (value) localStorage.setItem(KEY, JSON.stringify(value))
    else localStorage.removeItem(KEY)
  } catch {
    // no storage: stays in memory
  }
}

let current: Session | null = read()

function change(next: Session | null) {
  current = next
  write(next)
  listeners.forEach((l) => l())
}

export const session = {
  get: () => current,
  token: () => current?.token ?? null,
  set: (value: Session) => change(value),
  clear: () => change(null),
}

function subscribe(listener: () => void) {
  listeners.add(listener)
  return () => listeners.delete(listener)
}

/** Re-renders when the session changes (sign-in, sign-out, expired token). */
export function useSession(): Session | null {
  return useSyncExternalStore(subscribe, session.get)
}
