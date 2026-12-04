import { localToday, longDay } from '../../shared/dates'
import { useExercises, useWorkoutHistory } from '../training/api'
import { WorkoutRow } from '../training/WorkoutRow'

/**
 * A past day picked in the week strip (FR-26, FR-08): its date, the workouts finished on it (each opens with its
 * exercises and sets) or a rest day, and the way back to today.
 */
export function DayCard({ day, onBack }: { day: string; onBack: () => void }) {
  const history = useWorkoutHistory()
  const exercises = useExercises()
  const catalogue = new Map((exercises.data ?? []).map((exercise) => [exercise.id, exercise]))
  const workouts = (history.data ?? []).filter((workout) => localToday(new Date(workout.completedAt ?? workout.startedAt)) === day)

  return (
    <section aria-label={longDay(day)} className="flex flex-col gap-2">
      <div className="flex items-center justify-between">
        <h2 className="text-base font-semibold">{longDay(day)}</h2>
        <button type="button" onClick={onBack} className="h-9 rounded-full bg-surface px-3.5 text-[13px] text-lime">
          Back to today
        </button>
      </div>
      {history.isPending && <p className="text-sm text-muted">Loading…</p>}
      {history.data && workouts.length === 0 && (
        <p className="rounded-3xl bg-surface p-4 text-sm text-muted">Rest day: no workout was finished on this day.</p>
      )}
      {workouts.map((workout) => <WorkoutRow key={workout.id} workout={workout} catalogue={catalogue} />)}
    </section>
  )
}
