import type { SessionExercise, SetDraft, Suggestion } from './types'

export const DEFAULT_RPE = 8
const DEFAULT_REPS = 8
export const MAX_REPS = 100
export const RPE_CHOICES = [6, 6.5, 7, 7.5, 8, 8.5, 9, 9.5, 10] as const

/**
 * What the next-set panel starts with, so logging the planned set is a single tap (NFR-05):
 * 1. the exercise's last working set in this workout: the next set is usually the same;
 * 2. otherwise the suggestion for this exercise (FR-09), with the coach's numbers when the coach changed them;
 * 3. otherwise an empty bar and 8 reps, to adjust.
 */
export function prefill(exercise: SessionExercise, suggestion: Suggestion | null): SetDraft {
  const lastWorking = exercise.sets.filter((set) => !set.warmup).at(-1)
  if (lastWorking) {
    return { weightKg: lastWorking.weightKg, reps: lastWorking.reps, rpe: lastWorking.rpe ?? DEFAULT_RPE, warmup: false }
  }
  if (suggestion?.weightKg != null && suggestion.targetReps != null) {
    return { weightKg: suggestion.weightKg, reps: suggestion.targetReps, rpe: DEFAULT_RPE, warmup: false }
  }
  return { weightKg: 0, reps: DEFAULT_REPS, rpe: DEFAULT_RPE, warmup: false }
}

/** One weight step up or down, never below zero; rounded to grams so 2.5 steps never drift (0.1 + 0.2 ≠ 0.3). */
export function stepWeight(weightKg: number, stepKg: number, direction: 1 | -1): number {
  return Math.max(0, Math.round((weightKg + direction * stepKg) * 1000) / 1000)
}

export function stepReps(reps: number, direction: 1 | -1): number {
  return Math.min(MAX_REPS, Math.max(1, reps + direction))
}

const REASONS: Record<Suggestion['reason'], string> = {
  INCREASE: 'Increase',
  HOLD: 'Hold',
  DELOAD: 'Deload',
  TOO_HARD: 'Too hard',
}

/** The chip shown on an exercise: who decided, and what to do. */
export function describeSuggestion(suggestion: Suggestion): { label: string; target: string | null } {
  const target =
    suggestion.weightKg != null && suggestion.targetReps != null
      ? `${formatKg(suggestion.weightKg)} × ${suggestion.targetReps}`
      : null
  switch (suggestion.status) {
    case 'MODIFIED':
      return { label: 'Set by your coach', target }
    case 'APPROVED':
      return { label: `${REASONS[suggestion.reason]} · approved by your coach`, target }
    case 'BLOCKED':
      return { label: 'Paused by your coach', target: null }
    default:
      return { label: REASONS[suggestion.reason], target }
  }
}

export function formatKg(kg: number): string {
  return `${Number(kg.toFixed(3))} kg`
}
