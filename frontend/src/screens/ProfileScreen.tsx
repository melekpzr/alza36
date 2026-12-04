import { api, type CreditBalance } from '../api'
import { authApi } from '../api/auth'
import type { Account } from '../api/session'
import { Loadable } from '../components/Loadable'
import { NotificationPrompt } from '../components/NotificationPrompt'
import { formatDayMonth } from '../dates'
import { useLoad } from '../hooks/useLoad'
import { hrefOf } from '../hooks/useRoute'
import { THEMES, useTheme } from '../theme'
import { t } from '../i18n'

const FULL_PERCENT = 100

/** Account, AI credits, appearance, notifications and field management. */
export function ProfileScreen({ account }: { account: Account | null }) {
  const [theme, setTheme] = useTheme()
  return (
    <div className="screen">
      <div className="screen-head">
        <h2 className="screen-title">{t.profile.title}</h2>
        {account && (
          <p className="profile-account">
            {account.displayName && <span className="profile-name">{account.displayName}</span>}
            <span className="muted">{account.email}</span>
          </p>
        )}
      </div>

      <Credits />

      <fieldset className="setting">
        <legend>{t.profile.theme}</legend>
        <div className="segmented">
          {THEMES.map((option) => (
            <label key={option} data-checked={theme === option}>
              <input
                type="radio"
                name="theme"
                checked={theme === option}
                onChange={() => setTheme(option)}
              />
              {t.profile.themes[option]}
            </label>
          ))}
        </div>
      </fieldset>

      {!api.demo && (
        <section className="setting" aria-labelledby="notifications-title">
          <h3 className="panel-title" id="notifications-title">{t.profile.notifications}</h3>
          <p className="muted">{t.profile.notificationsLead}</p>
          <NotificationPrompt />
        </section>
      )}

      <section className="setting" aria-labelledby="profile-fields-title">
        <h3 className="panel-title" id="profile-fields-title">{t.profile.fields}</h3>
        <div className="actions">
          <a className="secondary" href={hrefOf({ name: 'fields' })}>{t.profile.editTopics}</a>
          <a className="secondary" href={hrefOf({ name: 'newField' })}>{t.profile.addField}</a>
        </div>
      </section>

      {account && (
        <div className="actions">
          <button type="button" className="secondary" onClick={() => void authApi.signOut()}>
            {t.profile.signOut}
          </button>
        </div>
      )}
    </div>
  )
}

/** This month's AI credits: how much is left and when they start again. */
function Credits() {
  const { state, reload } = useLoad(api.credits, t.profile.creditsFailed)
  return (
    <section className="setting" aria-labelledby="credits-title">
      <h3 className="panel-title" id="credits-title">{t.profile.credits}</h3>
      <Loadable state={state} loadingText={t.profile.creditsLoading} errorTitle={t.profile.creditsFailed} onRetry={reload}>
        {(credits) => <CreditView credits={credits} />}
      </Loadable>
    </section>
  )
}

function CreditView({ credits }: { credits: CreditBalance }) {
  const percent = credits.limit === 0 ? FULL_PERCENT : Math.min(FULL_PERCENT, (credits.used / credits.limit) * FULL_PERCENT)
  return (
    <div className="credits">
      <div className="accuracy-row">
        <span className="accuracy-name">{t.profile.plans[credits.plan] ?? credits.plan}</span>
        <span className="accuracy-value">{t.profile.creditsRemaining(credits.remaining)}</span>
      </div>
      <span className="meter" aria-hidden="true">
        <span style={{ width: `${percent}%` }} />
      </span>
      <p className="muted">{t.profile.creditsUsed(Math.min(credits.used, credits.limit), credits.limit)}</p>
      {credits.remaining === 0 && <p role="status">{t.profile.creditsEmpty}</p>}
      <p className="muted">{t.profile.creditsRenew(formatDayMonth(credits.renewsOn))}</p>
      <p className="muted credits-lead">{t.profile.creditsLead}</p>
    </div>
  )
}
