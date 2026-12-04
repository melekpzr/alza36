import { forgetPush } from '../push'
import { takeGoogleAnswer } from './googleRedirect'
import { post, request } from './http'
import { session, type Session } from './session'

/** Which sign-in methods are enabled. A null googleClientId means Google sign-in is not configured. */
export interface AuthOptions {
  googleClientId: string | null
  devLogin: boolean
}

/** The browser's time zone; written to the account on first sign-in, "today" and notification times follow it. */
function timeZone(): string | undefined {
  try {
    return Intl.DateTimeFormat().resolvedOptions().timeZone
  } catch {
    return undefined
  }
}

async function start(path: string, body: Record<string, unknown>): Promise<Session> {
  const created = await post<Session>(path, { ...body, timeZone: timeZone() })
  session.set(created)
  return created
}

export const authApi = {
  options: () => request<AuthOptions>('/auth/options'),
  /** credential: the ID token returned by Google's sign-in button */
  google: (credential: string) => start('/auth/google', { credential }),
  /** Development only: sign-in with an e-mail, without Google */
  dev: (email: string) => start('/auth/dev', { email }),
  /** First this device's push subscription is deleted (needs the session), then the session ends. */
  signOut: async () => {
    await forgetPush()
    session.clear()
  },
}

let redirectSignIn: Promise<Session> | null = null

/** Called once at start-up: completes a sign-in when Google has just sent the user back to this page. */
export function finishGoogleRedirect() {
  try {
    const idToken = takeGoogleAnswer()
    if (idToken) redirectSignIn = authApi.google(idToken)
  } catch (e) {
    redirectSignIn = Promise.reject(e)
  }
  // The sign-in screen reports the outcome; this only keeps the browser from logging an unhandled rejection
  redirectSignIn?.catch(() => undefined)
}

/** The sign-in started by Google's redirect, while the sign-in screen waits for it; null when there is none. */
export const redirectedSignIn = () => redirectSignIn
