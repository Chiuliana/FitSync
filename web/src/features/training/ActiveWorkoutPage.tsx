import { useEffect, useMemo, useState } from 'react'
import { Link, useParams } from 'react-router'
import { ArrowRightIcon, BackIcon, RedoIcon, TimerIcon, UndoIcon } from '../../shared/ui/icons'
import { useChangeWorkout, useExercises, useSuggestion, useWorkout, type WorkoutChange } from './api'
import { ExercisePanel } from './ExercisePanel'
import { ExercisePicker } from './ExercisePicker'
import { formatKg, prefill } from './prefill'
import { RestTimer } from './RestTimer'
import { WorkoutSummary } from './WorkoutSummary'
import type { Exercise, Workout } from './types'

/**
 * The active workout (ui-design canvas: ActiveWorkout; FR-05, FR-07, FR-09, NFR-05): one exercise at a time, with a
 * segment for each so the client can move between them, undo and redo (the Command pattern on the backend), the rest
 * timer, and completing. The workout id is in the address, so a refresh or a phone that locks in the middle of a set
 * comes back to the same workout.
 */
export function ActiveWorkoutPage() {
  const { workoutId = '' } = useParams()
  const workout = useWorkout(workoutId)
  const exercises = useExercises()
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
        <p role="alert" className="text-danger">{workout.error.message}</p>
        <Link to="/" className="text-lime">Back to today</Link>
      </main>
    )
  }
  if (workout.data.completedAt) {
    return <WorkoutSummary workout={workout.data} catalogue={catalogue} />
  }
  return <Logging workout={workout.data} catalogue={catalogue} allExercises={exercises.data ?? []} />
}

interface LoggingProps {
  workout: Workout
  catalogue: Map<string, Exercise>
  allExercises: Exercise[]
}

function Logging({ workout, catalogue, allExercises }: LoggingProps) {
  const change = useChangeWorkout(workout.id)
  const [focus, setFocus] = useState(0)
  const [picking, setPicking] = useState(false)
  const [resting, setResting] = useState(false)
  const count = workout.exercises.length
  const index = Math.min(focus, Math.max(0, count - 1))
  const current = workout.exercises[index]
  const busy = change.isPending
  const workingSets = workout.exercises.flatMap((exercise) => exercise.sets).filter((set) => !set.warmup).length

  const send = (next: WorkoutChange, onDone?: (saved: Workout) => void) =>
    change.mutate(next, { onSuccess: (saved) => onDone?.(saved) })

  return (
    <main className="mx-auto flex min-h-dvh max-w-[390px] flex-col gap-3 px-4 pt-6 pb-6">
      <header className="flex items-center gap-2">
        <Link to="/train" aria-label="Back to workouts" className="flex size-11 items-center justify-center rounded-full bg-surface text-chalk">
          <BackIcon size={18} />
        </Link>
        <div className="flex min-w-0 flex-1 flex-col gap-px">
          <h1 className="truncate text-[15px] font-bold">{workout.notes ?? 'Free workout'}</h1>
          <span className="inline-flex items-center gap-1.5 text-xs text-muted">
            <span aria-hidden="true" className="size-[7px] rounded-full bg-lime" />
            <Elapsed since={workout.startedAt} /> · {workingSets} {workingSets === 1 ? 'set' : 'sets'}
          </span>
        </div>
        <button type="button" aria-label="Undo" disabled={!workout.canUndo || busy} onClick={() => send({ kind: 'undo' })}
          className="flex size-11 items-center justify-center rounded-full bg-surface text-chalk disabled:text-[#55565b]">
          <UndoIcon size={18} />
        </button>
        <button type="button" aria-label="Redo" disabled={!workout.canRedo || busy} onClick={() => send({ kind: 'redo' })}
          className="flex size-11 items-center justify-center rounded-full bg-surface text-chalk disabled:text-[#55565b]">
          <RedoIcon size={18} />
        </button>
      </header>

      {count > 1 && (
        <nav aria-label="Exercises" className="grid gap-1" style={{ gridTemplateColumns: `repeat(${count}, minmax(0, 1fr))` }}>
          {workout.exercises.map((exercise, position) => (
            <button key={exercise.id} type="button" aria-current={position === index ? 'step' : undefined}
              aria-label={`${position + 1}. ${catalogue.get(exercise.exerciseId)?.name ?? 'Exercise'}`}
              onClick={() => setFocus(position)} className="flex h-5 items-center">
              <span className={`h-1 w-full rounded-sm ${position === index ? 'bg-lime'
                : exercise.sets.some((set) => !set.warmup) ? 'bg-olive-text/50' : 'bg-line'}`} />
            </button>
          ))}
        </nav>
      )}

      {change.error && (
        <p role="alert" className="rounded-2xl bg-danger/10 px-4 py-3 text-sm text-danger">{change.error.message}</p>
      )}

      {current ? (
        <ExercisePanel key={current.id} exercise={current} catalogue={catalogue.get(current.exerciseId)}
          position={`${index + 1} / ${count}`} busy={busy}
          onLogSet={(draft) => send({ kind: 'addSet', sessionExerciseId: current.id, draft })}
          onEditSet={(setId, draft, done) => send({ kind: 'editSet', setId, draft }, done)}
          onRemoveSet={(setId) => send({ kind: 'removeSet', setId })} />
      ) : (
        <p className="rounded-3xl bg-surface p-5 text-sm text-muted">Add the first exercise to start logging.</p>
      )}

      {picking && (
        <ExercisePicker exercises={allExercises} onClose={() => setPicking(false)}
          onPick={(exercise) => {
            setPicking(false)
            send({ kind: 'addExercise', exerciseId: exercise.id }, (saved) => setFocus(saved.exercises.length - 1))
          }} />
      )}

      <div className="mt-auto flex flex-col gap-2.5 pt-2">
        <div className="flex gap-2.5">
          {current && (
            <button type="button" onClick={() => setResting(true)}
              className="flex h-[52px] flex-1 items-center gap-2.5 rounded-full bg-surface pr-2 pl-[18px] text-sm font-semibold">
              <span className="text-lime"><TimerIcon size={18} /></span>Rest
              <span className="font-display ml-auto inline-flex h-9 items-center rounded-full bg-ground px-3 text-[15px]">1:30</span>
            </button>
          )}
          {index < count - 1 ? (
            <button type="button" onClick={() => setFocus(index + 1)}
              className="flex h-[52px] flex-1 items-center justify-center gap-2 rounded-full border-[1.5px] border-[#3a3b40] text-sm font-semibold">
              Next exercise<ArrowRightIcon size={16} />
            </button>
          ) : !picking && (
            <button type="button" disabled={busy} onClick={() => setPicking(true)}
              className="h-[52px] flex-1 rounded-full border-[1.5px] border-dashed border-[#3a3b40] text-sm text-muted">
              + Add exercise
            </button>
          )}
        </div>
        <button type="button" disabled={workingSets === 0 || busy} onClick={() => send({ kind: 'complete' })}
          className="h-14 rounded-full bg-chalk font-semibold text-ground disabled:opacity-40">
          Complete workout
        </button>
      </div>

      {resting && current && (
        <Rest exerciseId={current.exerciseId} catalogue={catalogue} workout={workout} onClose={() => setResting(false)} />
      )}
    </main>
  )
}

/** The rest timer for the exercise in focus, with its next set from the same prefill as the panel. */
function Rest({ exerciseId, catalogue, workout, onClose }: { exerciseId: string; catalogue: Map<string, Exercise>;
  workout: Workout; onClose: () => void }) {
  const suggestion = useSuggestion(exerciseId)
  const exercise = workout.exercises.find((item) => item.exerciseId === exerciseId)!
  const next = prefill(exercise, suggestion.data ?? null)
  const done = exercise.sets.filter((set) => !set.warmup).length
  const name = catalogue.get(exerciseId)?.name ?? 'Exercise'
  return (
    <RestTimer title={done > 0 ? `Set ${done} done · ${name}` : name} equipment={catalogue.get(exerciseId)?.equipment ?? ''}
      upNext={`Set ${done + 1} · ${formatKg(next.weightKg)} × ${next.reps} reps`} onClose={onClose} />
  )
}

/** The time since the workout started, "24:18" or "1:02:05", ticking every second. */
function Elapsed({ since }: { since: string }) {
  const [now, setNow] = useState(() => Date.now())
  useEffect(() => {
    const tick = setInterval(() => setNow(Date.now()), 1000)
    return () => clearInterval(tick)
  }, [])
  const seconds = Math.max(0, Math.floor((now - new Date(since).getTime()) / 1000))
  const hours = Math.floor(seconds / 3600)
  const minutes = Math.floor((seconds % 3600) / 60)
  const rest = String(seconds % 60).padStart(2, '0')
  return <span>{hours > 0 ? `${hours}:${String(minutes).padStart(2, '0')}:${rest}` : `${minutes}:${rest}`}</span>
}
