import { describe, expect, it } from 'vitest'
import { hrefOf, routeOf, type Route } from './useRoute'

describe('routes', () => {
  const routes: Route[] = [
    { name: 'home' },
    { name: 'field', fieldId: '00000000-0000-0000-0000-000000000001' },
    { name: 'fieldSettings', fieldId: 'abc' },
    { name: 'fieldEdit', fieldId: 'abc' },
    { name: 'newField' },
    { name: 'newField', request: 'Çocuk gelişimi & oyun' },
    { name: 'fields' },
    { name: 'fieldTopics', fieldId: 'abc' },
    { name: 'placement' },
    { name: 'progress' },
    { name: 'profile' },
  ]

  it.each(routes)('round-trips %j', (route) => {
    expect(routeOf(hrefOf(route))).toEqual(route)
  })

  it('opens the field from a notification url', () => {
    expect(routeOf('#/alan/123')).toEqual({ name: 'field', fieldId: '123' })
  })

  it('still opens the fields tab from its earlier address', () => {
    expect(routeOf('#/konular')).toEqual({ name: 'fields' })
  })

  it('falls back to home for empty or unknown addresses', () => {
    expect(routeOf('')).toEqual({ name: 'home' })
    expect(routeOf('#/bilinmeyen')).toEqual({ name: 'home' })
  })
})
