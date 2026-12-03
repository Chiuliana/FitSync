import { Link } from 'react-router'
import { describeSuggestion } from './prefill'
import { useSuggestions } from './api'
import type { Exercise, Workout } from './types'

/** After completing (ui-design: Workout complete): what was done, and what the engine suggests for next time (FR-09). */
export function WorkoutSummary({ workout, catalogue }: { workout: Workout; catalogue: Map<string, Exercise> }) {
  const exerciseIds = [...new Set(workout.exercises.map((exercise) => exercise.exerciseId))]
  const suggestions = useSuggestions(exerciseIds)
  const workingSets = workout.exercises.flatMap((exercise) => exercise.sets).filter((set) => !set.warmup)

  return (
    <main className="mx-auto flex min-h-dvh max-w-md flex-col gap-6 px-5 py-8">
      <header>
        <p className="text-xs font-semibold tracking-[0.08em] text-pulse uppercase">Workout complete</p>
        <h1 className="font-display mt-1 text-3xl font-bold tracking-tight">Well done!</h1>
        <p className="mt-2 text-muted">
          {workout.exercises.length} exercises · {workingSets.length} working sets
        </p>
      </header>
      <section className="flex flex-col gap-2" aria-label="Next time">
        <h2 className="text-xs font-semibold tracking-[0.08em] text-muted uppercase">Next time</h2>
        {exerciseIds.map((exerciseId, index) => {
          const suggestion = suggestions[index]?.data
          const described = suggestion ? describeSuggestion(suggestion) : null
          return (
            <div key={exerciseId} className="flex items-center justify-between rounded-2xl bg-surface px-4 py-3">
              <span>{catalogue.get(exerciseId)?.name ?? 'Exercise'}</span>
              <span className="text-sm text-olive-text">
                {described ? [described.label, described.target].filter(Boolean).join(' · ') : '—'}
              </span>
            </div>
          )
        })}
      </section>
      <Link to="/" className="flex h-14 items-center justify-center rounded-full bg-lime font-semibold text-ground">
        Back to today
      </Link>
    </main>
  )
}
