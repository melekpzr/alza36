const HH_MM_LENGTH = 5
const DATE_PART_LENGTH = 2
const PAD = '0'

const twoDigits = (n: number) => String(n).padStart(DATE_PART_LENGTH, PAD)

/** The server may return "07:30" or "07:30:00"; screens and forms use "07:30". */
export const hhmm = (time: string) => time.slice(0, HH_MM_LENGTH)

/** Today's local date, YYYY-MM-DD. */
export function localIsoDate(date = new Date()): string {
  return `${date.getFullYear()}-${twoDigits(date.getMonth() + 1)}-${twoDigits(date.getDate())}`
}
