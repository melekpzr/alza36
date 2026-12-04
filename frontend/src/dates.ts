import { t } from './i18n'

// Date texts. Dates come from the backend as "YYYY-MM-DD" and are read as local days.

const MS_PER_DAY = 86_400_000
const DAYS_PER_WEEK = 7
const DAYS_PER_MONTH = 30
/** Below this many days the distance is said in days, below MONTHS_FROM in weeks, otherwise in months. */
const WEEKS_FROM = 14
const MONTHS_FROM = 60
const DAY_HEADING: Intl.DateTimeFormatOptions = { day: 'numeric', month: 'long', weekday: 'long' }
const WEEKDAY_SHORT: Intl.DateTimeFormatOptions = { weekday: 'short' }
const WEEKDAY_LONG: Intl.DateTimeFormatOptions = { weekday: 'long' }
const DAY_MONTH: Intl.DateTimeFormatOptions = { day: 'numeric', month: 'long' }

function parseLocal(iso: string): Date {
  const [y, m, d] = iso.split('-').map(Number)
  return new Date(y, m - 1, d)
}

/** The day heading in the active language, e.g. "13 October Tuesday". */
export function formatDayHeading(iso: string): string {
  return new Intl.DateTimeFormat(t.locale, DAY_HEADING).format(parseLocal(iso))
}

/** The short weekday name, e.g. "Mon"; for the week row. */
export function formatWeekdayShort(iso: string): string {
  return new Intl.DateTimeFormat(t.locale, WEEKDAY_SHORT).format(parseLocal(iso))
}

/** The full weekday name, for screen readers. */
export function formatWeekday(iso: string): string {
  return new Intl.DateTimeFormat(t.locale, WEEKDAY_LONG).format(parseLocal(iso))
}

/** The day and month, e.g. "1 November". */
export function formatDayMonth(iso: string): string {
  return new Intl.DateTimeFormat(t.locale, DAY_MONTH).format(parseLocal(iso))
}

/** When the next review is, relative to today: "tomorrow", "in 6 days", "in 3 weeks". */
export function formatNextReview(nextIso: string, todayIso: string): string {
  const days = Math.round((parseLocal(nextIso).getTime() - parseLocal(todayIso).getTime()) / MS_PER_DAY)
  if (days <= 0) return t.dates.today
  if (days === 1) return t.dates.tomorrow
  if (days < WEEKS_FROM) return t.dates.inDays(days)
  if (days < MONTHS_FROM) return t.dates.inWeeks(Math.round(days / DAYS_PER_WEEK))
  return t.dates.inMonths(Math.round(days / DAYS_PER_MONTH))
}
