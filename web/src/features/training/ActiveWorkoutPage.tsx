import { useMemo, useState } from 'react'
import { Link, useParams } from 'react-router'
import { useChangeWorkout, useExercises, useWorkout, type WorkoutChange } from './api'
import { ExerciseCard } from './ExerciseCard'
import { ExercisePicker } from './ExercisePicker'
import { WorkoutSummary } from './WorkoutSummary'
import type { Exercise } from './types'

/**
 * The active workout (ui-design: ActiveWorkout; FR-05, FR-07, FR-09, NFR-05). The workout id is in the address, so
 * a refresh or a phone that locks in the middle of a set comes back to the same workout.
 */
export function ActiveWorkoutPage() {
  const { workoutId = '' } = useParams()
  const workout = useWorkout(workoutId)
  const exercises = useExercises()
  const change = useChangeWorkout(workoutId)
  const [picking, setPicking] = useState(false)
  const catalogue = useMemo(
    () => new Map<string, Exercise>((exercises.data ?? []).map((exercise) => [exercise.id, exercise])),
    [exercises.data],
  )

  if (workout.isPending) {
    return <p className="p-8 text-muted">Loading the workout…</p>
  }
  if (workout.isError) {
    return (
      <main className="mx-auto flex max-w-md flex-col gap-4 p-8">
        <p role="alert" className="text-danger">
          {workout.error.message}
        </p>
        <Link to="/" className="text-lime">
          Back to today
        </Link>
      </main>
    )
  }
  if (workout.data.completedAt) {
    return <WorkoutSummary workout={workout.data} catalogue={catalogue} />
  }

  const send = (next: WorkoutChange) => change.mutate(next)
  const busy = change.isPending
  const hasWorkingSet = workout.data.exercises.some((exercise) => exercise.sets.some((set) => !set.warmup))

  return (
    <main className="mx-auto flex min-h-dvh max-w-md flex-col gap-4 px-4 pt-6 pb-32">
      <header className="flex items-center justify-between px-1">
        <div>
          <p className="text-xs font-semibold tracking-[0.08em] text-pulse uppercase">Active workout</p>
          <h1 className="font-display text-3xl font-bold tracking-tight">Today</h1>
        </div>
        <div className="flex gap-2">
          <button
            type="button"
            className="h-11 rounded-full border border-line px-4 text-sm disabled:opacity-40"
            disabled={!workout.data.canUndo || busy}
            onClick={() => send({ kind: 'undo' })}
          >
            Undo
          </button>
          <button
            type="button"
            className="h-11 rounded-full border border-line px-4 text-sm disabled:opacity-40"
            disabled={!workout.data.canRedo || busy}
            onClick={() => send({ kind: 'redo' })}
          >
            Redo
          </button>
        </div>
      </header>

      {change.error && (
        <p role="alert" className="rounded-2xl bg-danger/10 px-4 py-3 text-sm text-danger">
          {change.error.message}
        </p>
      )}

      {workout.data.exercises.map((exercise) => (
        <ExerciseCard
          key={exercise.id}
          exercise={exercise}
          catalogue={catalogue.get(exercise.exerciseId)}
          busy={busy}
          editable
          onLogSet={(draft) => send({ kind: 'addSet', sessionExerciseId: exercise.id, draft })}
          onRemoveSet={(setId) => send({ kind: 'removeSet', setId })}
        />
      ))}

      {picking ? (
        <ExercisePicker
          exercises={exercises.data ?? []}
          onPick={(exercise) => {
            setPicking(false)
            send({ kind: 'addExercise', exerciseId: exercise.id })
          }}
          onClose={() => setPicking(false)}
        />
      ) : (
        <button
          type="button"
          className="h-14 rounded-full border border-dashed border-line text-muted"
          onClick={() => setPicking(true)}
        >
          + Add exercise
        </button>
      )}

      <div className="fixed inset-x-0 bottom-0 bg-gradient-to-t from-ground via-ground/90 to-transparent px-4 pt-6 pb-6">
        <button
          type="button"
          className="mx-auto block h-14 w-full max-w-md rounded-full bg-chalk font-semibold text-ground disabled:opacity-40"
          disabled={!hasWorkingSet || busy}
          onClick={() => send({ kind: 'complete' })}
        >
          Complete workout
        </button>
      </div>
    </main>
  )
}
