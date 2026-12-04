import { useEffect, useState, type FormEvent } from 'react'
import { messageOf } from '../api'
import { authApi, redirectedSignIn, type AuthOptions } from '../api/auth'
import { startGoogleSignIn } from '../api/googleRedirect'
import { Fish } from '../components/Fish'
import { Loadable } from '../components/Loadable'
import { useAsyncAction } from '../hooks/useAsyncAction'
import { useLoad } from '../hooks/useLoad'
import { t } from '../i18n'

/** Sign-in: with Google; in development also with an e-mail. */
export function LoginScreen() {
  const { state, reload } = useLoad(authApi.options, t.errors.loadSignIn)
  return (
    <div className="screen login">
      <div className="screen-head">
        <Fish className="login-fish" />
        <h2 className="screen-title">{t.app.tagline}</h2>
        <p className="lead">{t.login.lead}</p>
      </div>
      <Loadable state={state} loadingText={t.app.loading} errorTitle={t.login.optionsFailed} onRetry={reload}>
        {(options) => <SignInOptions options={options} />}
      </Loadable>
    </div>
  )
}

function SignInOptions({ options }: { options: AuthOptions }) {
  if (!options.googleClientId && !options.devLogin) {
    return <p className="notice">{t.login.notConfigured}</p>
  }
  return (
    <div className="login-options">
      {options.googleClientId && <GoogleButton clientId={options.googleClientId} />}
      {options.devLogin && <DevLogin />}
    </div>
  )
}

const DEV_EMAIL = 'demo@alza36.local'
const GOOGLE_LOGO_SIZE = 18

/**
 * Sign-in with Google by redirect: Google's own page shows the account chooser and sends the user back here.
 * When the page was opened by that redirect, the sign-in is completed here.
 */
function GoogleButton({ clientId }: { clientId: string }) {
  const [redirect] = useState(redirectedSignIn)
  const [pending, setPending] = useState(redirect !== null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    if (!redirect) return
    let cancelled = false
    redirect
      .catch((e) => !cancelled && setError(messageOf(e)))
      .finally(() => !cancelled && setPending(false))
    return () => {
      cancelled = true
    }
  }, [redirect])

  function signIn() {
    setPending(true)
    startGoogleSignIn(clientId)
  }

  return (
    <div className="login-google">
      <button type="button" className="google-button" onClick={signIn} disabled={pending}>
        <GoogleLogo />
        <span>{pending ? t.login.signingIn : t.login.google}</span>
      </button>
      {error && <p className="error-text" role="alert">{error}</p>}
    </div>
  )
}

/** Google's "G" mark, as its sign-in branding asks. */
function GoogleLogo() {
  return (
    <svg width={GOOGLE_LOGO_SIZE} height={GOOGLE_LOGO_SIZE} viewBox="0 0 48 48" aria-hidden="true">
      <path fill="#EA4335" d="M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.72 17.74 9.5 24 9.5z" />
      <path fill="#4285F4" d="M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 5.48-4.78 7.18l7.73 6c4.51-4.18 7.09-10.36 7.09-17.65z" />
      <path fill="#FBBC05" d="M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 16.46 0 20.12 0 24c0 3.88.92 7.54 2.56 10.78l7.97-6.19z" />
      <path fill="#34A853" d="M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 2.3-6.26 0-11.57-4.22-13.47-9.91l-7.98 6.19C6.51 42.62 14.62 48 24 48z" />
    </svg>
  )
}

function DevLogin() {
  const [email, setEmail] = useState(DEV_EMAIL)
  const signIn = useAsyncAction(authApi.dev)

  function submit(event: FormEvent) {
    event.preventDefault()
    if (email.trim()) void signIn.run(email.trim())
  }

  return (
    <form className="login-dev" onSubmit={submit}>
      <p className="muted">{t.login.devHint}</p>
      <label className="sr-only" htmlFor="dev-email">
        {t.login.email}
      </label>
      <div className="request-row">
        <input
          id="dev-email"
          type="email"
          className="text-input"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          disabled={signIn.pending}
        />
        <button type="submit" className="secondary" disabled={!email.trim() || signIn.pending}>
          {signIn.pending ? t.login.entering : t.login.enter}
        </button>
      </div>
      {signIn.error && <p className="error-text" role="alert">{signIn.error}</p>}
    </form>
  )
}
