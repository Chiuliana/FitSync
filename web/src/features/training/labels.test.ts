import { describe, expect, it } from 'vitest'
import { describeSets, rpeRange, strategyFor, topSet, volumeKg } from './labels'
import type { Exercise, WorkoutSet } from './types'

const set = (weightKg: number, reps: number, rpe: number | null = 8, warmup = false): WorkoutSet =>
  ({ id: `${weightKg}-${reps}`, weightKg, reps, rpe, warmup })
const BENCH: Exercise = { id: 'b', name: 'Bench', muscleGroup: 'CHEST', equipment: 'BARBELL', type: 'COMPOUND',
  weightStepKg: 2.5 }
const CURL: Exercise = { ...BENCH, type: 'ISOLATION' }

describe('the exercise labels', () => {
  it('names the strategy the engine uses: the goal for compounds, double progression for isolation', () => {
    expect(strategyFor(BENCH, 'CUT')).toBe('RPE')
    expect(strategyFor(BENCH, 'BULK')).toBe('LINEAR')
    expect(strategyFor(BENCH, 'MAINTAIN')).toBe('DOUBLE')
    expect(strategyFor(BENCH, null)).toBe('DOUBLE')
    expect(strategyFor(CURL, 'BULK')).toBe('DOUBLE')
  })

  it('sums and describes only the working sets', () => {
    const sets = [set(40, 10, null, true), set(80, 8, 7), set(80, 8, 8), set(82.5, 6, 9)]
    expect(volumeKg(sets)).toBe(1775)
    expect(topSet(sets)?.weightKg).toBe(82.5)
    expect(describeSets(sets)).toBe('80 × 8, 8, 82.5 × 6')
    expect(rpeRange(sets)).toBe('RPE 7–9')
    expect(rpeRange([set(80, 8, 8)])).toBe('RPE 8')
    expect(topSet([set(40, 10, null, true)])).toBeNull()
  })
})
