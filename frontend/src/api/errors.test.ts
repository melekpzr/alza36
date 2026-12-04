import { describe, expect, it } from 'vitest'
import { messageForCode } from './errors'

describe('messageForCode', () => {
  it('fills placeholders with the backend arguments in order', () => {
    expect(messageForCode('FIELD_REQUEST_LENGTH', ['2', '80'])).toBe('Alan adı 2 ile 80 karakter arasında olmalı.')
    expect(messageForCode('TOO_MANY_TOPICS', ['50'])).toBe('En fazla 50 konu seçebilirsin.')
  })

  it('returns undefined for unknown or missing codes so the caller can fall back', () => {
    expect(messageForCode('NO_SUCH_CODE')).toBeUndefined()
    expect(messageForCode(undefined)).toBeUndefined()
  })

  it('ignores arguments for texts without placeholders', () => {
    expect(messageForCode('QUESTION_NOT_FOUND', ['42'])).toBe('Soru bulunamadı.')
  })
})
