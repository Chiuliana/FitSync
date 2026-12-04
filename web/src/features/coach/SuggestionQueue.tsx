import { useExercises } from '../training/api'
import { useReviewSuggestion } from './api'
import { SuggestionRow } from './SuggestionRow'
import type { ClientSuggestion } from './types'

/** Used when the exercise catalogue cannot tell the weight step (a barbell's 2.5 kg). */
const DEFAULT_STEP_KG = 2.5

/**
 * "Progression suggestions" (ui-design canvas: CoachClients; FR-18): the suggestions waiting for the coach, the
 * oldest first, each with Approve, Modify and Block. The weight step of the override comes from the exercise.
 */
export function SuggestionQueue({ queue }: { queue: ClientSuggestion[] }) {
  const exercises = useExercises()
  const review = useReviewSuggestion()
  const stepOf = (exerciseId: string) =>
    exercises.data?.find((exercise) => exercise.id === exerciseId)?.weightStepKg ?? DEFAULT_STEP_KG
  return (
    <section aria-labelledby="queue-title" className="flex min-w-0 flex-[1_1_420px] flex-col gap-3 rounded-[28px] bg-surface-2 p-5">
      <div className="flex items-center justify-between">
        <h2 id="queue-title" className="text-lg font-semibold">Progression suggestions</h2>
        <span className="text-xs text-muted">Generated after each workout</span>
      </div>
      {review.error && (
        <p role="alert" className="text-sm text-danger">{review.error.message}</p>
      )}
      {queue.length === 0 ? (
        <p className="text-sm text-muted">Nothing to review. Suggestions appear after your clients’ workouts.</p>
      ) : (
        <ul className="flex flex-col gap-3">
          {queue.map((suggestion) => (
            <SuggestionRow
              key={suggestion.id}
              suggestion={suggestion}
              weightStepKg={stepOf(suggestion.exerciseId)}
              reviewing={review.isPending && review.variables?.suggestion.id === suggestion.id}
              onReview={(decision) => review.mutate({ suggestion, review: decision })}
            />
          ))}
        </ul>
      )}
    </section>
  )
}
