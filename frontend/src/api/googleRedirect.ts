import { t } from '../i18n'
import { ApiError } from './errors'

// Google sign-in by full-page redirect (OpenID Connect, response_type=id_token). Popups do not work reliably on
// iPhone Safari, and the redirect always shows Google's account chooser, so another account can be picked.
// Google sends the user back to this page with the ID token in the address fragment; the backend verifies it.

const GOOGLE_AUTH_URL = 'https://accounts.google.com/o/oauth2/v2/auth'
const SCOPES = 'openid email profile'
const RESPONSE_TYPE = 'id_token'
const PROMPT = 'select_account'
const PENDING_KEY = 'alza36.googleSignIn'
const ID_TOKEN_PARAM = 'id_token'
const ERROR_PARAM = 'error'
const STATE_PARAM = 'state'
const HOME_HASH = '#/'
const RANDOM_BYTES = 16
const HEX = 16
const HEX_DIGITS = 2
/** Status used for sign-in failures detected in the browser, before the backend is involved. */
const SIGN_IN_FAILED = 401

interface Pending {
  state: string
  nonce: string
}

function randomId(): string {
  const bytes = crypto.getRandomValues(new Uint8Array(RANDOM_BYTES))
  return Array.from(bytes, (b) => b.toString(HEX).padStart(HEX_DIGITS, '0')).join('')
}

/** Google returns to the page root; the app's own routes live in the fragment. */
const redirectUri = () => `${window.location.origin}/`

/** Leaves the app for Google's account chooser. */
export function startGoogleSignIn(clientId: string) {
  const pending: Pending = { state: randomId(), nonce: randomId() }
  try {
    sessionStorage.setItem(PENDING_KEY, JSON.stringify(pending))
  } catch {
    // Without storage the answer cannot be matched to this request; finishing will report a failure
  }
  const params = new URLSearchParams({
    client_id: clientId,
    redirect_uri: redirectUri(),
    response_type: RESPONSE_TYPE,
    scope: SCOPES,
    state: pending.state,
    nonce: pending.nonce,
    prompt: PROMPT,
  })
  window.location.assign(`${GOOGLE_AUTH_URL}?${params}`)
}

function takePending(): Pending | null {
  try {
    const raw = sessionStorage.getItem(PENDING_KEY)
    sessionStorage.removeItem(PENDING_KEY)
    return raw ? (JSON.parse(raw) as Pending) : null
  } catch {
    return null
  }
}

/** The nonce inside the ID token; it ties the token to the request this page started. */
function nonceOf(idToken: string): string | undefined {
  try {
    const payload = idToken.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
    return (JSON.parse(atob(payload)) as { nonce?: string }).nonce
  } catch {
    return undefined
  }
}

const failed = () => new ApiError(SIGN_IN_FAILED, t.errors.codes.GOOGLE_SIGN_IN_FAILED, 'GOOGLE_SIGN_IN_FAILED')

/**
 * Reads Google's answer from the address, if the page was opened by it, and removes it from the address bar.
 * Returns the verified ID token, null when the page was not opened by Google, or throws when sign-in failed.
 * A cancelled chooser counts as "not opened by Google": the sign-in screen simply stays.
 */
export function takeGoogleAnswer(): string | null {
  const fragment = new URLSearchParams(window.location.hash.slice(1))
  const idToken = fragment.get(ID_TOKEN_PARAM)
  if (!idToken && !fragment.has(ERROR_PARAM)) return null
  window.history.replaceState(null, '', `${window.location.pathname}${HOME_HASH}`)
  const pending = takePending()
  if (!idToken) return null
  if (!pending || fragment.get(STATE_PARAM) !== pending.state || nonceOf(idToken) !== pending.nonce) throw failed()
  return idToken
}
