import type { Goal } from '../account/types'
import type { Exercise, WorkoutSet } from './types'

const MUSCLES: Record<string, string> = {
  CHEST: 'Chest', BACK: 'Back', SHOULDERS: 'Shoulders', BICEPS: 'Biceps', TRICEPS: 'Triceps',
  QUADRICEPS: 'Quads', HAMSTRINGS: 'Hamstrings', GLUTES: 'Glutes', CALVES: 'Calves', CORE: 'Core',
}
const EQUIPMENT: Record<string, string> = {
  BARBELL: 'Barbell', DUMBBELL: 'Dumbbell', MACHINE: 'Machine', CABLE: 'Cable', BODYWEIGHT: 'Bodyweight',
}

export const muscle = (group: string) => MUSCLES[group] ?? group
export const equipment = (kind: string) => EQUIPMENT[kind] ?? kind
export const kind = (type: string) => (type === 'COMPOUND' ? 'Compound' : 'Isolation')

/** "Chest · Barbell · Compound", and "· step 2.5 kg" when asked. */
export function exerciseMeta(exercise: Exercise, withStep = false): string {
  const parts = [muscle(exercise.muscleGroup), equipment(exercise.equipment), kind(exercise.type)]
  return parts.join(' · ') + (withStep ? ` · step ${exercise.weightStepKg} kg` : '')
}

/** The library's filters: the design's body parts, each covering the catalogue's muscle groups. */
export const BODY_PARTS: { label: string; groups: string[] | null }[] = [
  { label: 'All', groups: null },
  { label: 'Chest', groups: ['CHEST'] },
  { label: 'Back', groups: ['BACK'] },
  { label: 'Legs', groups: ['QUADRICEPS', 'HAMSTRINGS', 'GLUTES', 'CALVES'] },
  { label: 'Shoulders', groups: ['SHOULDERS'] },
  { label: 'Arms', groups: ['BICEPS', 'TRICEPS'] },
  { label: 'Core', groups: ['CORE'] },
]

export type Strategy = 'LINEAR' | 'DOUBLE' | 'RPE'
export const STRATEGY_LABELS: Record<Strategy, string> = { LINEAR: 'Linear', DOUBLE: 'Double', RPE: 'RPE-based' }

/**
 * The progression strategy the engine uses for this client and exercise (FR-09, Strategy and Abstract Factory on the
 * backend): an isolation exercise always moves by double progression; a compound one follows the goal, cut by RPE,
 * bulk linearly, maintain by double progression. Without a profile the backend's default goal is maintain.
 */
export function strategyFor(exercise: Exercise, goal: Goal | null | undefined): Strategy {
  if (exercise.type !== 'COMPOUND') {
    return 'DOUBLE'
  }
  return goal === 'CUT' ? 'RPE' : goal === 'BULK' ? 'LINEAR' : 'DOUBLE'
}

export const working = (sets: WorkoutSet[]) => sets.filter((set) => !set.warmup)

/** The weight moved in the working sets: weight × reps, added up. */
export function volumeKg(sets: WorkoutSet[]): number {
  return Math.round(working(sets).reduce((sum, set) => sum + set.weightKg * set.reps, 0))
}

/** The heaviest working set, or `null` when there is none. */
export function topSet(sets: WorkoutSet[]): WorkoutSet | null {
  return working(sets).reduce<WorkoutSet | null>((top, set) => (!top || set.weightKg > top.weightKg ? set : top), null)
}

/**
 * The best estimated one-rep max of the working sets (Epley: weight × (1 + reps / 30); one rep is the weight itself),
 * from sets of at most 12 reps, rounded to 0.1 kg; the backend's ESTIMATED_1RM record uses the same formula.
 */
export function estimatedOneRepMax(sets: WorkoutSet[]): number | null {
  const estimates = working(sets)
    .filter((set) => set.reps <= 12 && set.weightKg > 0)
    .map((set) => (set.reps === 1 ? set.weightKg : Math.round(set.weightKg * (1 + set.reps / 30) * 10) / 10))
  return estimates.length > 0 ? Math.max(...estimates) : null
}

/** "80 × 8, 8, 8, 7" when the weight stays, "80 × 8, 82.5 × 6" when it changes. */
export function describeSets(sets: WorkoutSet[]): string {
  const groups: { kg: number; reps: number[] }[] = []
  for (const set of working(sets)) {
    const last = groups.at(-1)
    if (last && last.kg === set.weightKg) {
      last.reps.push(set.reps)
    } else {
      groups.push({ kg: set.weightKg, reps: [set.reps] })
    }
  }
  return groups.map((group) => `${Number(group.kg.toFixed(3))} × ${group.reps.join(', ')}`).join(', ')
}

/** "RPE 8" or "RPE 7–8", or an empty string when no set has one. */
export function rpeRange(sets: WorkoutSet[]): string {
  const rpes = working(sets).map((set) => set.rpe).filter((rpe): rpe is number => rpe !== null)
  if (rpes.length === 0) {
    return ''
  }
  const low = Math.min(...rpes)
  const high = Math.max(...rpes)
  return low === high ? `RPE ${low}` : `RPE ${low}–${high}`
}

export function formatNumber(value: number): string {
  return value.toLocaleString('en-US')
}
