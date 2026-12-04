/** The training API's shapes, as the backend sends them (Training module, `WorkoutView` and friends). */

export interface WorkoutSet {
  id: string
  reps: number
  weightKg: number
  /** `null` for a warm-up. */
  rpe: number | null
  warmup: boolean
}

export interface SessionExercise {
  /** The exercise's id inside this workout; `exerciseId` is the catalogue exercise. */
  id: string
  exerciseId: string
  sets: WorkoutSet[]
}

export interface Workout {
  id: string
  startedAt: string
  completedAt: string | null
  notes: string | null
  exercises: SessionExercise[]
  canUndo: boolean
  canRedo: boolean
}

export interface Exercise {
  id: string
  name: string
  muscleGroup: string
  equipment: string
  type: string
  weightStepKg: number
}

export type SuggestionStatus = 'PROPOSED' | 'SUPERSEDED' | 'APPROVED' | 'MODIFIED' | 'BLOCKED'
export type ProgressionReason = 'INCREASE' | 'HOLD' | 'DELOAD' | 'TOO_HARD'

export interface Suggestion {
  id: string
  exerciseId: string
  /** What to do next time: the coach's numbers when modified, `null` when the coach blocked the suggestion. */
  weightKg: number | null
  targetReps: number | null
  reason: ProgressionReason
  status: SuggestionStatus
  proposedWeightKg: number
  proposedReps: number
}

/** The values of the next set to log. */
export interface SetDraft {
  weightKg: number
  reps: number
  rpe: number
  warmup: boolean
}

/** `GET /api/v1/exercises/{id}/history` (FR-08): the client's completed workouts with the exercise, newest first. */
/** A personal record: its value in kg (for the volume, weight × reps added up) and the workout it was set in. */
export interface RecordView {
  weightKg: number
  workoutId: string
  achievedAt: string
}

export interface ExerciseHistory {
  exerciseId: string
  /** The heaviest working set ever, and the workout it was lifted in; `null` before the first one. */
  maxWeight: RecordView | null
  /** The best estimated one-rep max (Epley), from sets of at most 12 reps; `null` before the first one. */
  estimatedOneRepMax?: RecordView | null
  /** The most weight × reps in one workout; `null` before the first one. */
  bestVolume?: RecordView | null
  workouts: { workoutId: string; completedAt: string; sets: WorkoutSet[] }[]
}
