import { describe, expect, it } from 'vitest'
import { describeSuggestion, formatKg, prefill, stepReps, stepWeight } from './prefill'
import type { SessionExercise, Suggestion } from './types'

const bench: SessionExercise = { id: 's1', exerciseId: 'bench', sets: [] }

function suggestion(part: Partial<Suggestion>): Suggestion {
  return {
    id: 'g1', exerciseId: 'bench', weightKg: 82.5, targetReps: 5, reason: 'INCREASE', status: 'PROPOSED',
    proposedWeightKg: 82.5, proposedReps: 5, ...part,
  }
}

describe('prefill', () => {
  it('starts the first set from the suggestion', () => {
    expect(prefill(bench, suggestion({}))).toEqual({ weightKg: 82.5, reps: 5, rpe: 8, warmup: false })
  })

  it('uses the coach’s numbers when the coach changed them', () => {
    expect(prefill(bench, suggestion({ status: 'MODIFIED', weightKg: 80, targetReps: 6 })))
      .toMatchObject({ weightKg: 80, reps: 6 })
  })

  it('repeats the last working set once there is one, ignoring warm-ups', () => {
    const logged: SessionExercise = {
      ...bench,
      sets: [
        { id: 'a', reps: 5, weightKg: 80, rpe: 7.5, warmup: false },
        { id: 'b', reps: 10, weightKg: 40, rpe: null, warmup: true },
      ],
    }
    expect(prefill(logged, suggestion({}))).toEqual({ weightKg: 80, reps: 5, rpe: 7.5, warmup: false })
  })

  it('starts empty without a suggestion, or when the coach paused it', () => {
    const empty = { weightKg: 0, reps: 8, rpe: 8, warmup: false }
    expect(prefill(bench, null)).toEqual(empty)
    expect(prefill(bench, suggestion({ status: 'BLOCKED', weightKg: null, targetReps: null }))).toEqual(empty)
  })
})

describe('steppers', () => {
  it('move the weight by the exercise’s step, never below zero, without float drift', () => {
    expect(stepWeight(80, 2.5, 1)).toBe(82.5)
    expect(stepWeight(1.25, 2.5, -1)).toBe(0)
    let kg = 0
    for (let i = 0; i < 3; i++) kg = stepWeight(kg, 0.1, 1)
    expect(kg).toBe(0.3)
  })

  it('keep reps from 1 to 100', () => {
    expect(stepReps(1, -1)).toBe(1)
    expect(stepReps(100, 1)).toBe(100)
    expect(stepReps(5, 1)).toBe(6)
  })
})

describe('describeSuggestion', () => {
  it.each([
    [suggestion({}), 'Increase', '82.5 kg × 5'],
    [suggestion({ reason: 'DELOAD', weightKg: 72.5 }), 'Deload', '72.5 kg × 5'],
    [suggestion({ reason: 'TOO_HARD' }), 'Too hard', '82.5 kg × 5'],
    [suggestion({ reason: 'HOLD', status: 'APPROVED' }), 'Hold · approved by your coach', '82.5 kg × 5'],
    [suggestion({ status: 'MODIFIED', weightKg: 80, targetReps: 6 }), 'Set by your coach', '80 kg × 6'],
    [suggestion({ status: 'BLOCKED', weightKg: null, targetReps: null }), 'Paused by your coach', null],
  ])('describes %#', (given, label, target) => {
    expect(describeSuggestion(given)).toEqual({ label, target })
  })

  it('writes kilograms without trailing zeros', () => {
    expect(formatKg(80)).toBe('80 kg')
    expect(formatKg(1.25)).toBe('1.25 kg')
  })
})
