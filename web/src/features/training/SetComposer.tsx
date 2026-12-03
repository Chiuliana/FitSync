import { useState } from 'react'
import { Stepper } from '../../shared/ui/Stepper'
import { formatKg, RPE_CHOICES, stepReps, stepWeight } from './prefill'
import type { SetDraft } from './types'

interface SetComposerProps {
  initial: SetDraft
  weightStepKg: number
  busy: boolean
  onLog: (draft: SetDraft) => void
}

/**
 * The next set of one exercise. It starts prefilled (see `prefill`), so the planned set is logged with one tap on
 * "Log set"; a change of weight or reps is one more tap each (NFR-05: at most 3 taps).
 */
export function SetComposer({ initial, weightStepKg, busy, onLog }: SetComposerProps) {
  const [draft, setDraft] = useState(initial)
  const change = (part: Partial<SetDraft>) => setDraft((current) => ({ ...current, ...part }))

  return (
    <div className="flex flex-col gap-4 rounded-3xl bg-surface-2 p-4">
      <div className="flex gap-2">
        <Stepper
          label="Weight"
          value={formatKg(draft.weightKg)}
          onDecrease={() => change({ weightKg: stepWeight(draft.weightKg, weightStepKg, -1) })}
          onIncrease={() => change({ weightKg: stepWeight(draft.weightKg, weightStepKg, 1) })}
        />
        <Stepper
          label="Reps"
          value={String(draft.reps)}
          onDecrease={() => change({ reps: stepReps(draft.reps, -1) })}
          onIncrease={() => change({ reps: stepReps(draft.reps, 1) })}
        />
      </div>
      <fieldset className="flex flex-col gap-2" disabled={draft.warmup}>
        <legend className="mb-2 text-[11px] font-semibold tracking-[0.08em] text-muted uppercase">RPE</legend>
        <div className="flex flex-wrap gap-1.5">
          {RPE_CHOICES.map((rpe) => (
            <button
              key={rpe}
              type="button"
              aria-pressed={!draft.warmup && draft.rpe === rpe}
              className="h-9 min-w-11 rounded-full border border-line px-2 text-sm aria-pressed:border-lime aria-pressed:bg-lime aria-pressed:text-ground disabled:opacity-40"
              onClick={() => change({ rpe })}
            >
              {rpe}
            </button>
          ))}
        </div>
      </fieldset>
      <div className="flex items-center gap-3">
        <label className="flex items-center gap-2 text-sm text-muted">
          <input
            type="checkbox"
            className="size-5 accent-lime"
            checked={draft.warmup}
            onChange={(e) => change({ warmup: e.target.checked })}
          />
          Warm-up
        </label>
        <button
          type="button"
          className="ml-auto h-12 flex-1 rounded-full bg-lime font-semibold text-ground disabled:opacity-60"
          disabled={busy}
          onClick={() => onLog(draft)}
        >
          Log set
        </button>
      </div>
    </div>
  )
}
