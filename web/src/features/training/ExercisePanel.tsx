import { useState } from 'react'
import { useSuggestion } from './api'
import { ExerciseIllustration } from './ExerciseIllustration'
import { equipment, kind } from './labels'
import { describeSuggestion, formatKg, prefill } from './prefill'
import { SetComposer } from './SetComposer'
import type { Exercise, SessionExercise, SetDraft, WorkoutSet } from './types'

interface ExercisePanelProps {
  exercise: SessionExercise
  catalogue: Exercise | undefined
  position: string
  busy: boolean
  onLogSet: (draft: SetDraft) => void
  onEditSet: (setId: string, draft: SetDraft, done: () => void) => void
  onRemoveSet: (setId: string) => void
}

/**
 * The exercise being done (ui-design canvas: ActiveWorkout): the illustration with the suggestion (FR-09), the sets
 * logged so far, and the next set. A logged set can be changed (FR-05, `PUT …/sets/{id}`) or removed.
 */
export function ExercisePanel({ exercise, catalogue, position, busy, onLogSet, onEditSet, onRemoveSet }: ExercisePanelProps) {
  const suggestion = useSuggestion(exercise.exerciseId)
  const [editing, setEditing] = useState<WorkoutSet | null>(null)
  const described = suggestion.data ? describeSuggestion(suggestion.data) : null
  const name = catalogue?.name ?? 'Exercise'
  const workingCount = exercise.sets.filter((set) => !set.warmup).length
  const numbers = new Map<string, string>()
  exercise.sets.reduce((count, set) => {
    numbers.set(set.id, set.warmup ? 'W' : String(count + 1))
    return set.warmup ? count : count + 1
  }, 0)

  return (
    <section aria-label={name} className="flex flex-col gap-3">
      <div className="relative h-[176px] overflow-hidden rounded-[28px] bg-[radial-gradient(80%_90%_at_50%_100%,#2a4a0e_0%,#17181b_70%)]">
        {catalogue && <ExerciseIllustration equipment={catalogue.equipment} className="absolute right-1 bottom-3 h-[140px] w-[190px] opacity-90" />}
        <span className="absolute top-3.5 left-4 inline-flex h-[26px] items-center rounded-full bg-ground/60 px-2.5 text-[11px] text-[#d4d4ce]">
          {position}{catalogue ? ` · ${equipment(catalogue.equipment)} · ${kind(catalogue.type)}` : ''}
        </span>
        <span className="absolute bottom-4 left-4 flex max-w-[60%] flex-col gap-2">
          <h2 className="font-display text-[26px] leading-none font-bold">{name}</h2>
          {described && (
            <span data-testid="suggestion"
              className="self-start rounded-full bg-lime px-2.5 py-1 text-[11px] font-bold text-ground">
              {described.label}{described.target && ` · ${described.target}`}
            </span>
          )}
        </span>
      </div>

      {exercise.sets.length > 0 && (
        <ol className="flex flex-col gap-1.5">
          {exercise.sets.map((set) => {
            const label = numbers.get(set.id)!
            return (
              <li key={set.id} className={`flex h-11 items-center gap-2 rounded-full pr-1.5 pl-3.5 text-sm ${
                editing?.id === set.id ? 'border border-lime bg-[#141a0c]' : 'bg-surface-2'}`}>
                <span className="w-5 text-[13px] text-muted">{label}</span>
                <span className="font-semibold tabular-nums">{formatKg(set.weightKg)}</span>
                <span className="tabular-nums">× {set.reps}</span>
                <span className="text-xs text-muted">{set.rpe != null ? `@${set.rpe}` : 'warm-up'}</span>
                <button type="button" aria-label={`Change set ${label}`} disabled={busy} onClick={() => setEditing(set)}
                  className="ml-auto h-8 rounded-full px-2.5 text-xs text-lime">Edit</button>
                <button type="button" aria-label={`Remove set ${label}`} disabled={busy} onClick={() => onRemoveSet(set.id)}
                  className="flex size-8 items-center justify-center rounded-full bg-line text-muted">✕</button>
              </li>
            )
          })}
        </ol>
      )}

      {!suggestion.isPending && (editing ? (
        <SetComposer key={`edit-${editing.id}`} weightStepKg={catalogue?.weightStepKg ?? 2.5} busy={busy}
          initial={{ weightKg: editing.weightKg, reps: editing.reps, rpe: editing.rpe ?? 8, warmup: editing.warmup }}
          actionLabel={`Save set ${numbers.get(editing.id)}`} onCancel={() => setEditing(null)}
          onSubmit={(draft) => onEditSet(editing.id, draft, () => setEditing(null))} />
      ) : (
        <SetComposer
          // A new key starts the panel again from the prefill: after each logged set, undo or redo.
          key={`${exercise.sets.map((set) => set.id).join()}|${suggestion.data?.id ?? ''}`}
          initial={prefill(exercise, suggestion.data ?? null)} weightStepKg={catalogue?.weightStepKg ?? 2.5}
          busy={busy} actionLabel={`Log set ${workingCount + 1}`} onSubmit={onLogSet} />
      ))}
    </section>
  )
}
