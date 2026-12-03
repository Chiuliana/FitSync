import { describeSuggestion, formatKg, prefill } from './prefill'
import { useSuggestion } from './api'
import { SetComposer } from './SetComposer'
import type { Exercise, SessionExercise, SetDraft } from './types'

interface ExerciseCardProps {
  exercise: SessionExercise
  catalogue: Exercise | undefined
  busy: boolean
  editable: boolean
  onLogSet: (draft: SetDraft) => void
  onRemoveSet: (setId: string) => void
}

/** One exercise of the workout: its suggestion, the sets logged so far, and the next set. */
export function ExerciseCard({ exercise, catalogue, busy, editable, onLogSet, onRemoveSet }: ExerciseCardProps) {
  const suggestion = useSuggestion(exercise.exerciseId)
  const described = suggestion.data ? describeSuggestion(suggestion.data) : null
  const name = catalogue?.name ?? 'Exercise'
  let workingNumber = 0

  return (
    <section className="flex flex-col gap-4 rounded-[28px] bg-surface p-5" aria-label={name}>
      <header className="flex flex-col gap-2">
        <h2 className="font-display text-xl font-bold tracking-tight">{name}</h2>
        {described && (
          <p className="w-fit rounded-full bg-lime/12 px-3 py-1 text-sm text-olive-text" data-testid="suggestion">
            {described.label}
            {described.target && <span className="text-chalk"> · {described.target}</span>}
          </p>
        )}
      </header>

      {exercise.sets.length > 0 && (
        <ol className="flex flex-col gap-1">
          {exercise.sets.map((set) => {
            const label = set.warmup ? 'W' : String(++workingNumber)
            return (
              <li key={set.id} className="flex h-11 items-center gap-3 rounded-2xl bg-surface-2 px-4 text-sm">
                <span className="w-5 font-semibold text-muted">{label}</span>
                <span className="font-semibold tabular-nums">{formatKg(set.weightKg)}</span>
                <span className="tabular-nums">× {set.reps}</span>
                <span className="text-muted">{set.rpe != null ? `RPE ${set.rpe}` : 'warm-up'}</span>
                {editable && (
                  <button
                    type="button"
                    className="ml-auto text-muted"
                    aria-label={`Remove set ${label}`}
                    disabled={busy}
                    onClick={() => onRemoveSet(set.id)}
                  >
                    ✕
                  </button>
                )}
              </li>
            )
          })}
        </ol>
      )}

      {editable && !suggestion.isPending && (
        <SetComposer
          // A new key starts the panel again from the prefill: after each logged set, undo or redo.
          key={`${exercise.sets.map((set) => set.id).join()}|${suggestion.data?.id ?? ''}`}
          initial={prefill(exercise, suggestion.data ?? null)}
          weightStepKg={catalogue?.weightStepKg ?? 2.5}
          busy={busy}
          onLog={onLogSet}
        />
      )}
    </section>
  )
}
