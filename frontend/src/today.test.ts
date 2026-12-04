import { describe, expect, it } from 'vitest'
import type { MyField } from './api'
import { nextField, remainingToday } from './today'

const field = (fieldId: string, today: MyField['today'], dailySize = 5): MyField => ({
  fieldId,
  name: fieldId,
  description: null,
  topicCount: 1,
  settings: { notifyAt: '08:00', notificationsEnabled: true, dailySize },
  today,
})

describe('today', () => {
  it('counts an unopened set with its planned size', () => {
    expect(remainingToday(field('a', null, 7))).toBe(7)
    expect(remainingToday(field('a', { total: 5, answered: 2 }))).toBe(3)
  })

  it('continues a started set before opening a new one', () => {
    const fields = [field('new', null), field('started', { total: 5, answered: 2 }), field('done', { total: 5, answered: 5 })]
    expect(nextField(fields)?.fieldId).toBe('started')
    expect(nextField(fields, 'started')?.fieldId).toBe('new')
    expect(nextField([field('done', { total: 5, answered: 5 })])).toBeUndefined()
  })
})
