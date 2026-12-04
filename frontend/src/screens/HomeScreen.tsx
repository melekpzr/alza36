import { api, type MyField } from '../api'
import { Fish } from '../components/Fish'
import { Icon } from '../components/Icon'
import { Loadable } from '../components/Loadable'
import { NotificationPrompt } from '../components/NotificationPrompt'
import { ProgressStrip, type SegmentState } from '../components/ProgressStrip'
import { WeekRow } from '../components/WeekRow'
import { formatDayHeading } from '../dates'
import { useLoad } from '../hooks/useLoad'
import { hrefOf } from '../hooks/useRoute'
import { hhmm, localIsoDate } from '../time'
import { nextField, remainingToday } from '../today'
import { t } from '../i18n'

function todayStatus(today: MyField['today']): string {
  if (!today) return t.home.notStartedToday
  if (today.answered === today.total) return t.home.completedToday
  return t.home.progress(today.answered, today.total)
}

function segmentsOf(today: NonNullable<MyField['today']>): SegmentState[] {
  return Array.from({ length: today.total }, (_, i) => (i < today.answered ? 'done' : 'todo'))
}

/** Home screen: what is waiting today, the streak, then the user's fields and their notification times. */
export function HomeScreen({ pendingPlacement }: { pendingPlacement: number }) {
  const { state, reload } = useLoad(api.myFields, t.errors.loadFields)
  const progress = useLoad(api.progress, t.errors.loadProgress)
  return (
    <div className="screen">
      <div className="screen-head">
        <p className="day">{formatDayHeading(localIsoDate())}</p>
        {state.status === 'ready' && <TodayHero fields={state.data} />}
        {progress.state.status === 'ready' && <WeekRow progress={progress.state.data} />}
        {!api.demo && <NotificationPrompt />}
        {pendingPlacement > 0 && (
          <p className="notice">
            {t.home.pendingPlacement(pendingPlacement)} <a href={hrefOf({ name: 'placement' })}>{t.home.startPlacement}</a>
          </p>
        )}
      </div>

      <section className="screen" aria-labelledby="fields-title">
        <h2 className="section-title" id="fields-title">{t.home.title}</h2>
        <Loadable state={state} loadingText={t.home.loading} errorTitle={t.home.failed} onRetry={reload}>
          {(fields) => (
            <ul className="field-cards">
              {fields.map((f) => (
                <li key={f.fieldId} className="field-card">
                  <a className="field-card-main" href={hrefOf({ name: 'field', fieldId: f.fieldId })}>
                    <span className="field-card-name">{f.name}</span>
                    <span className="field-card-status">{todayStatus(f.today)}</span>
                  </a>
                  {f.today && (
                    <ProgressStrip segments={segmentsOf(f.today)} label={todayStatus(f.today)} />
                  )}
                  <div className="field-card-meta">
                    <span className="muted">
                      {f.settings.notificationsEnabled ? t.home.notifyDaily(hhmm(f.settings.notifyAt)) : t.home.notificationsOff}
                    </span>
                    <a className="quiet-link" href={hrefOf({ name: 'fieldSettings', fieldId: f.fieldId })}>
                      {t.common.settings}
                    </a>
                  </div>
                </li>
              ))}
            </ul>
          )}
        </Loadable>
        <div className="actions">
          <a className="secondary" href={hrefOf({ name: 'newField' })}>
            {t.home.addField}
          </a>
        </div>
      </section>
    </div>
  )
}

/** The day's call to action: how many questions are waiting and where to start. */
function TodayHero({ fields }: { fields: MyField[] }) {
  const waiting = fields.reduce((sum, f) => sum + remainingToday(f), 0)
  const next = nextField(fields)
  if (!next) {
    return (
      <section className="hero" data-done="true">
        <Fish className="hero-fish" />
        <h2 className="hero-title">{t.home.allDoneTitle}</h2>
        <p className="hero-lead">{t.home.allDone}</p>
      </section>
    )
  }
  const started = next.today !== null && next.today.answered > 0
  return (
    <section className="hero">
      <Fish className="hero-fish" />
      <h2 className="hero-title">{t.home.waiting(waiting)}</h2>
      <p className="hero-lead">{started ? t.home.continueWith(next.name) : t.home.startWith(next.name)}</p>
      <a className="primary hero-action" href={hrefOf({ name: 'field', fieldId: next.fieldId })}>
        {started ? t.home.continue : t.home.start}
        <Icon name="arrow" size={20} />
      </a>
    </section>
  )
}
