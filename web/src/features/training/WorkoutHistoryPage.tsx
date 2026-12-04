import { Link } from 'react-router'
import { ClientLayout } from '../../app/ClientLayout'
import { localToday, longDay } from '../../shared/dates'
import { BackIcon } from '../../shared/ui/icons'
import { useExercises, useWorkoutHistory } from './api'
import { WorkoutRow } from './WorkoutRow'
import type { Workout } from './types'

/**
 * Workout history (FR-08): the client's completed workouts of the last 90 days, by day, newest first. Each one opens
 * with every exercise and set; an exercise's own history is one tap further.
 */
export function WorkoutHistoryPage() {
  const history = useWorkoutHistory()
  const exercises = useExercises()
  const catalogue = new Map((exercises.data ?? []).map((exercise) => [exercise.id, exercise]))
  const days = byDay(history.data ?? [])

  return (
    <ClientLayout>
      <header className="flex items-center gap-3">
        <Link to="/train" aria-label="Back to workouts" className="flex size-11 items-center justify-center rounded-full bg-surface text-chalk">
          <BackIcon size={18} />
        </Link>
        <div className="flex flex-col">
          <span className="text-[13px] text-muted">Last 90 days</span>
          <h1 className="font-display text-[28px] font-bold tracking-[-0.02em]">History</h1>
        </div>
      </header>
      {history.isPending && <p className="text-muted">Loading your workouts…</p>}
      {history.isError && <p role="alert" className="text-danger">{history.error.message}</p>}
      {history.data && history.data.length === 0 && (
        <p className="rounded-3xl bg-surface p-4 text-sm text-muted">No completed workouts in the last 90 days yet.</p>
      )}
      {days.map(([day, workouts]) => (
        <section key={day} aria-label={longDay(day)} className="flex flex-col gap-2">
          <h2 className="text-[13px] font-semibold text-muted">{longDay(day)}</h2>
          {workouts.map((workout) => <WorkoutRow key={workout.id} workout={workout} catalogue={catalogue} />)}
        </section>
      ))}
    </ClientLayout>
  )
}

/** The workouts grouped by the client's own day they were finished on, keeping the newest-first order. */
export function byDay(workouts: Workout[]): [string, Workout[]][] {
  const days = new Map<string, Workout[]>()
  for (const workout of workouts) {
    const day = localToday(new Date(workout.completedAt ?? workout.startedAt))
    days.set(day, [...(days.get(day) ?? []), workout])
  }
  return [...days.entries()]
}
