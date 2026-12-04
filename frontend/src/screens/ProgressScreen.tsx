import { api, type Progress } from '../api'
import { Loadable } from '../components/Loadable'
import { WeekRow } from '../components/WeekRow'
import { formatWeekday, formatWeekdayShort } from '../dates'
import { useLoad } from '../hooks/useLoad'
import { t } from '../i18n'

const PERCENT = 100

const percentOf = (part: number, whole: number) => (whole === 0 ? 0 : Math.round((part / whole) * PERCENT))

/** Streak, the last seven days and accuracy per field. */
export function ProgressScreen() {
  const { state, reload } = useLoad(api.progress, t.errors.loadProgress)
  return (
    <div className="screen">
      <div className="screen-head">
        <h2 className="screen-title">{t.progress.title}</h2>
      </div>
      <Loadable state={state} loadingText={t.progress.loading} errorTitle={t.progress.failed} onRetry={reload}>
        {(progress) => <ProgressView progress={progress} />}
      </Loadable>
    </div>
  )
}

function ProgressView({ progress }: { progress: Progress }) {
  const accuracy = progress.totalAnswered === 0
    ? t.progress.noValue
    : t.progress.percent(percentOf(progress.totalCorrect, progress.totalAnswered))
  const most = Math.max(1, ...progress.week.map((d) => d.answered))
  const today = progress.week[progress.week.length - 1]?.date
  return (
    <>
      <WeekRow progress={progress} />

      <dl className="stats">
        <Stat value={String(progress.streak)} label={t.progress.streak} />
        <Stat value={String(progress.longestStreak)} label={t.progress.longestStreak} />
        <Stat value={String(progress.totalAnswered)} label={t.progress.answered} />
        <Stat value={accuracy} label={t.progress.accuracy} />
      </dl>

      {progress.totalAnswered === 0 && <p className="muted">{t.progress.empty}</p>}

      <section className="panel" aria-labelledby="week-title">
        <h3 className="panel-title" id="week-title">{t.progress.weekTitle}</h3>
        <ol className="bars">
          {progress.week.map((day) => (
            <li
              key={day.date}
              data-today={day.date === today}
              aria-label={t.progress.dayAnswered(formatWeekday(day.date), day.answered, day.correct)}
            >
              <span className="bar-count" aria-hidden="true">{day.answered > 0 ? day.answered : ''}</span>
              <span className="bar" aria-hidden="true">
                <span className="bar-fill" style={{ height: `${percentOf(day.answered, most)}%` }} />
              </span>
              <span className="bar-day" aria-hidden="true">{formatWeekdayShort(day.date)}</span>
            </li>
          ))}
        </ol>
      </section>

      {progress.fields.length > 0 && (
        <section className="panel" aria-labelledby="accuracy-title">
          <h3 className="panel-title" id="accuracy-title">{t.progress.fieldsTitle}</h3>
          <ul className="accuracy">
            {progress.fields.map((f) => {
              const percent = percentOf(f.correct, f.answered)
              return (
                <li key={f.fieldId}>
                  <div className="accuracy-row">
                    <span className="accuracy-name">{f.name}</span>
                    <span className="accuracy-value">
                      {f.answered === 0 ? t.progress.noValue : t.progress.percent(percent)}
                    </span>
                  </div>
                  <span className="meter" aria-hidden="true">
                    <span style={{ width: `${percent}%` }} />
                  </span>
                  <span className="muted accuracy-note">
                    {f.answered === 0 ? t.progress.fieldNoAnswers : t.progress.fieldScore(f.correct, f.answered)}
                  </span>
                </li>
              )
            })}
          </ul>
        </section>
      )}
    </>
  )
}

function Stat({ value, label }: { value: string; label: string }) {
  return (
    <div className="stat">
      <dt>{label}</dt>
      <dd>{value}</dd>
    </div>
  )
}
