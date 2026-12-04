import type { Progress } from '../api'
import { formatWeekday, formatWeekdayShort } from '../dates'
import { Icon } from './Icon'
import { t } from '../i18n'

/** The streak and the last seven days: a filled dot for each day with an answer, today outlined. */
export function WeekRow({ progress }: { progress: Progress }) {
  const today = progress.week[progress.week.length - 1]?.date
  const hint = progress.streak === 0 ? t.home.noStreak : progress.answeredToday ? null : t.home.keepStreak
  return (
    <section className="streak" aria-label={t.home.weekLabel}>
      <p className="streak-count">
        <Icon name="flame" />
        <span>{t.home.streak(progress.streak)}</span>
      </p>
      <ol className="week">
        {progress.week.map((day) => (
          <li
            key={day.date}
            data-active={day.answered > 0}
            data-today={day.date === today}
            aria-label={
              day.answered > 0
                ? t.home.dayAnswered(formatWeekday(day.date), day.answered)
                : t.home.dayEmpty(formatWeekday(day.date))
            }
          >
            <span className="week-dot" aria-hidden="true" />
            <span className="week-day" aria-hidden="true">{formatWeekdayShort(day.date)}</span>
          </li>
        ))}
      </ol>
      {hint && <p className="muted streak-hint">{hint}</p>}
    </section>
  )
}
