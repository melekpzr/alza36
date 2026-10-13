import { describe, expect, it } from 'vitest'
import { formatDayHeading, formatNextReview } from './dates'

describe('formatNextReview', () => {
  const today = '2026-10-13'
  it.each([
    ['2026-10-13', 'bugün'],
    ['2026-10-14', 'yarın'],
    ['2026-10-19', '6 gün sonra'],
    ['2026-10-28', '2 hafta sonra'],
    ['2027-01-11', '3 ay sonra'],
  ])('%s → %s', (next, expected) => {
    expect(formatNextReview(next, today)).toBe(expected)
  })

  it('crosses daylight-saving changes without off-by-one', () => {
    expect(formatNextReview('2026-03-30', '2026-03-28')).toBe('2 gün sonra')
  })
})

describe('formatDayHeading', () => {
  it('writes the Turkish day and month', () => {
    expect(formatDayHeading('2026-10-13')).toBe('13 Ekim Salı')
  })
})
