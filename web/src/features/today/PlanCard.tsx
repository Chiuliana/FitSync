import { useNavigate } from 'react-router'
import { PlayIcon } from '../../shared/ui/icons'
import { useExercises, useStartWorkout, useSuggestions } from '../training/api'
import type { Suggestion } from '../training/types'
import type { NextPlanDay } from './planDay'
import type { Dashboard } from './types'

interface PlanCardProps {
  /** The next day of the coach's plan; `null` without a plan (a free workout). */
  next: NextPlanDay | null
  doneThisWeek: number
  /** Today's training from the dashboard; undefined while it loads or when it could not be read. */
  training: Dashboard['training'] | undefined
}

/**
 * The big green card of the design (ui-design canvas: Dashboard): the next plan day (FR-17), a bar for each plan day
 * of the week (dark when done), the first progression suggestion for the day's exercises (FR-09), and the way into
 * the active workout (FR-05), named after the day and with its exercises added. The whole card is the start button.
 */
export function PlanCard({ next, doneThisWeek, training }: PlanCardProps) {
  const navigate = useNavigate()
  const start = useStartWorkout()
  const exercises = useExercises()
  const dayExercises = next?.day.exercises ?? []
  const suggestions = useSuggestions(dayExercises.map((exercise) => exercise.exerciseId))
  const suggestion = suggestions.map((query) => query.data).find((found): found is Suggestion =>
    found !== null && found !== undefined && found.weightKg !== null)
  const suggestedName = suggestion && exercises.data?.find((exercise) => exercise.id === suggestion.exerciseId)?.name
  const trainedToday = training !== undefined && training.workouts > 0

  return (
    <section aria-label="Training" className="flex flex-col gap-2">
      <button
        type="button"
        aria-label="Start workout"
        aria-describedby="plan-card-details"
        disabled={start.isPending}
        onClick={() => start.mutate(next ? { name: next.day.name, exerciseIds: dayExercises.map((exercise) => exercise.exerciseId) } : {},
          { onSuccess: (workout) => navigate(`/workouts/${workout.id}`) })}
        className="flex flex-col gap-2.5 rounded-[28px] bg-lime p-[18px] text-left text-ground disabled:opacity-70"
      >
        <span id="plan-card-details" className="flex flex-col gap-2.5">
          <span className="flex justify-between text-xs font-semibold">
            <span>{next ? `Up next · Week ${next.weekNumber}, Day ${next.dayNumber}` : 'Today'}</span>
            {next && <span>{dayExercises.length} {dayExercises.length === 1 ? 'exercise' : 'exercises'}</span>}
          </span>
          <span className="flex items-end justify-between gap-3">
            <span className="font-display text-[30px] leading-none font-bold">
              {next ? next.day.name : 'Free workout'}
            </span>
            {next && (
              <span className="flex h-[34px] max-w-[150px] flex-1 gap-[3px]" aria-hidden="true">
                {Array.from({ length: next.daysPerWeek }, (_, index) => (
                  <span key={index} className={`flex-1 rounded-[2px] ${index < doneThisWeek ? 'bg-ground' : 'bg-ground/30'}`} />
                ))}
              </span>
            )}
          </span>
        </span>
        <span className="flex items-center justify-between gap-2 text-[13px] font-semibold">
          {suggestion && suggestedName ? (
            <span className="inline-flex h-7 items-center gap-1.5 rounded-full bg-ground px-3 text-lime">
              {arrow(suggestion)}{suggestedName} {suggestion.weightKg} kg suggested
            </span>
          ) : trainedToday ? (
            <span className="inline-flex h-7 items-center rounded-full bg-ground px-3 text-lime">
              ✓ {training.workouts} done today · {training.workingSets} sets
            </span>
          ) : (
            <span>{next ? 'Your weights are filled in' : 'No plan from a coach yet'}</span>
          )}
          <span className="flex size-10 shrink-0 items-center justify-center rounded-full bg-ground text-chalk">
            <PlayIcon />
          </span>
        </span>
      </button>
      {start.error && (
        <p role="alert" className="text-sm text-danger">
          {start.error.message}
        </p>
      )}
    </section>
  )
}

/** Up for more weight, down for a lighter one (deload, too hard); nothing to keep the same weight. */
function arrow(suggestion: Suggestion): string {
  switch (suggestion.reason) {
    case 'INCREASE':
      return '↑ '
    case 'DELOAD':
    case 'TOO_HARD':
      return '↓ '
    default:
      return ''
  }
}
