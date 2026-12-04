import { Link } from 'react-router'
import type { Exercise, Workout } from './types'

/**
 * "What you did" (FR-08): every exercise of a workout with each of its sets, in the order they were logged. The
 * exercise's name opens its history. Warm-ups are marked and do not count in the totals.
 */
export function WorkoutLog({ workout, catalogue }: { workout: Workout; catalogue: Map<string, Exercise> }) {
  if (workout.exercises.length === 0) {
    return null
  }
  return (
    <section aria-labelledby="log-title" className="relative flex flex-col gap-2.5">
      <h2 id="log-title" className="text-base font-semibold">What you did</h2>
      <ol className="flex flex-col gap-2">
        {workout.exercises.map((item) => {
          const exercise = catalogue.get(item.exerciseId)
          let working = 0
          return (
            <li key={item.id} className="flex flex-col gap-1.5 rounded-3xl bg-surface p-4">
              <Link to={`/exercises/${item.exerciseId}/history`} className="flex items-center justify-between font-semibold">
                {exercise?.name ?? 'Exercise'}
                <span className="text-xs font-normal text-lime">History ›</span>
              </Link>
              {item.sets.length === 0 ? (
                <p className="text-[13px] text-muted">No sets logged</p>
              ) : (
                <ol aria-label={`${exercise?.name ?? 'Exercise'} sets`} className="flex flex-col gap-1 text-sm tabular-nums">
                  {item.sets.map((set) => {
                    if (!set.warmup) {
                      working += 1
                    }
                    return (
                      <li key={set.id} className="flex items-center gap-3">
                        <span className="w-16 text-xs text-muted">{set.warmup ? 'Warm-up' : `Set ${working}`}</span>
                        <span className="flex-1">{Number(set.weightKg.toFixed(3))} kg × {set.reps}</span>
                        {set.rpe !== null && <span className="text-xs text-muted">RPE {set.rpe}</span>}
                      </li>
                    )
                  })}
                </ol>
              )}
            </li>
          )
        })}
      </ol>
    </section>
  )
}
