// Same as the backend's PlacementScorer; used only in demo mode.
// Change both together (placementLevel.test.ts checks the same scenarios).

export interface Evidence {
  difficulty: number
  correct: boolean
}

const MIN = 1
const MAX = 5
const MIDDLE = 3
export const DEFAULT_LEVEL = 2

export function placementLevel(evidence: Evidence[]): number {
  if (evidence.length === 0) return DEFAULT_LEVEL
  let best = DEFAULT_LEVEL
  let bestViolations = Infinity
  for (let level = MIN; level <= MAX; level++) {
    const violations = evidence.filter((e) => (e.correct ? level < e.difficulty : level >= e.difficulty)).length
    const closer =
      Math.abs(level - MIDDLE) < Math.abs(best - MIDDLE) ||
      (Math.abs(level - MIDDLE) === Math.abs(best - MIDDLE) && level < best)
    if (violations < bestViolations || (violations === bestViolations && closer)) {
      best = level
      bestViolations = violations
    }
  }
  return best
}
