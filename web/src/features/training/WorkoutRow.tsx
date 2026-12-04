import { Link } from 'react-router'
import { ArrowRightIcon } from '../../shared/ui/icons'
import { formatNumber, volumeKg, working } from './labels'
import type { Exercise, Workout } from './types'

/** One completed workout as a row: name, time, exercises, sets and volume. It opens the workout with its sets. */
export function WorkoutRow({ workout, catalogue }: { workout: Workout; catalogue: Map<string, Exercise> }) {
  const sets = workout.exercises.flatMap((exercise) => exercise.sets)
  const names = [...new Set(workout.exercises.map((exercise) => catalogue.get(exercise.exerciseId)?.name ?? 'Exercise'))]
  const finished = new Date(workout.completedAt ?? workout.startedAt)
  const minutes = Math.max(1, Math.round((finished.getTime() - new Date(workout.startedAt).getTime()) / 60000))
  return (
    <Link to={`/workouts/${workout.id}`} className="flex items-center gap-3 rounded-3xl bg-surface p-4">
      <span className="flex min-w-0 flex-1 flex-col gap-1">
        <span className="flex items-baseline justify-between gap-2">
          <b className="truncate">{workout.notes ?? 'Workout'}</b>
          <span className="shrink-0 text-xs text-muted">
            {finished.toLocaleTimeString('en-GB', { hour: '2-digit', minute: '2-digit' })} · {minutes} min
          </span>
        </span>
        <span className="truncate text-[13px] text-muted">{names.join(' · ') || 'No exercises'}</span>
        <span className="text-xs text-lime tabular-nums">
          {working(sets).length} sets · {formatNumber(volumeKg(sets))} kg
        </span>
      </span>
      <ArrowRightIcon size={16} />
    </Link>
  )
}
