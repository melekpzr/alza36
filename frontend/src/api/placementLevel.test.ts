import { describe, expect, it } from 'vitest'
import { DEFAULT_LEVEL, placementLevel } from './placementLevel'

// The same scenarios as the backend's PlacementScoringTest.
describe('placementLevel', () => {
  it.each([
    [[[2, true], [4, true]], 4],
    [[[2, true], [4, false]], 3],
    [[[2, false], [4, false]], 1],
    [[[2, false], [4, true]], 4],
    [[[3, true]], 3],
    [[[3, false]], 2],
  ] as [[number, boolean][], number][])('%j → %i', (pairs, expected) => {
    expect(placementLevel(pairs.map(([difficulty, correct]) => ({ difficulty, correct })))).toBe(expected)
  })

  it('gives the default without evidence', () => {
    expect(placementLevel([])).toBe(DEFAULT_LEVEL)
  })
})
