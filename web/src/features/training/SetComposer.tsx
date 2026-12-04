import { useState } from 'react'
import { formatKg, RPE_CHOICES, stepReps, stepWeight } from './prefill'
import type { SetDraft } from './types'

interface SetComposerProps {
  initial: SetDraft
  weightStepKg: number
  busy: boolean
  /** "Log set 3", or "Save set 2" when a logged set is being changed. */
  actionLabel: string
  onSubmit: (draft: SetDraft) => void
  /** Only while changing a logged set. */
  onCancel?: () => void
}

/**
 * The next set (ui-design canvas: ActiveWorkout): big weight and reps with the neighbouring values above and below,
 * the RPE, warm-up, and one button. It starts prefilled (see `prefill`), so the planned set is one tap (NFR-05: at
 * most 3 taps). The same panel changes a logged set.
 */
export function SetComposer({ initial, weightStepKg, busy, actionLabel, onSubmit, onCancel }: SetComposerProps) {
  const [draft, setDraft] = useState(initial)
  const change = (part: Partial<SetDraft>) => setDraft((current) => ({ ...current, ...part }))
  const heavier = stepWeight(draft.weightKg, weightStepKg, 1)
  const lighter = stepWeight(draft.weightKg, weightStepKg, -1)

  return (
    <div className="flex flex-col gap-3">
      <div className="grid grid-cols-2 gap-2.5">
        <BigStepper label="Weight" unit="kg" shown={formatKg(draft.weightKg)} above={formatKg(heavier)} below={formatKg(lighter)}
          highlight onLess={() => change({ weightKg: lighter })} onMore={() => change({ weightKg: heavier })} />
        <BigStepper label="Reps" unit="reps" shown={`${draft.reps} reps`} above={String(stepReps(draft.reps, 1))}
          below={String(stepReps(draft.reps, -1))} onLess={() => change({ reps: stepReps(draft.reps, -1) })}
          onMore={() => change({ reps: stepReps(draft.reps, 1) })} />
      </div>
      <fieldset disabled={draft.warmup} className="flex items-center gap-1">
        <legend className="sr-only">RPE</legend>
        <span aria-hidden="true" className="w-9 text-xs text-muted">RPE</span>
        {RPE_CHOICES.map((rpe) => (
          <button key={rpe} type="button" aria-pressed={!draft.warmup && draft.rpe === rpe} onClick={() => change({ rpe })}
            className="h-9 flex-1 rounded-full bg-surface text-[12px] font-semibold aria-pressed:bg-chalk aria-pressed:text-ground disabled:opacity-40">
            {rpe}
          </button>
        ))}
      </fieldset>
      <div className="flex items-center gap-3">
        <label className="flex items-center gap-2 text-sm text-muted">
          <input type="checkbox" className="size-5 accent-lime" checked={draft.warmup}
            onChange={(event) => change({ warmup: event.target.checked })} />
          Warm-up
        </label>
        {onCancel && (
          <button type="button" onClick={onCancel} className="ml-auto h-10 rounded-full border border-line px-4 text-sm">Cancel</button>
        )}
      </div>
      <button type="button" disabled={busy} onClick={() => onSubmit(draft)}
        className="flex h-14 items-center justify-center gap-2.5 rounded-full bg-lime text-base font-bold text-ground disabled:opacity-60">
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="3" strokeLinecap="round" aria-hidden="true">
          <path d="M5 12l5 5 9-10" />
        </svg>
        {actionLabel}
      </button>
    </div>
  )
}

interface BigStepperProps {
  label: string
  unit: string
  shown: string
  above: string
  below: string
  highlight?: boolean
  onLess: () => void
  onMore: () => void
}

function BigStepper({ label, unit, shown, above, below, highlight, onLess, onMore }: BigStepperProps) {
  const round = highlight ? 'bg-[#22301a]' : 'bg-line'
  return (
    <div className={`flex items-center justify-between rounded-[26px] p-2 ${highlight ? 'border-[1.5px] border-lime bg-[#141a0c]' : 'bg-surface'}`}>
      <button type="button" aria-label={`Less ${label.toLowerCase()}`} onClick={onLess}
        className={`size-11 rounded-full text-xl text-chalk ${round}`}>−</button>
      <span className="flex flex-col items-center leading-none">
        <span aria-hidden="true" className="font-display text-[13px] font-bold text-[#5d6650]">{above.replace(' kg', '')}</span>
        <output aria-label={label} className="font-display my-0.5 text-[28px] font-bold">
          {shown.replace(` ${unit}`, '')}<span className="sr-only"> {unit}</span>
        </output>
        <span aria-hidden="true" className="font-display text-[13px] font-bold text-[#5d6650]">{below.replace(' kg', '')}</span>
        <span aria-hidden="true" className="mt-1 text-[10px] tracking-[0.1em] text-muted uppercase">{unit}</span>
      </span>
      <button type="button" aria-label={`More ${label.toLowerCase()}`} onClick={onMore}
        className={`size-11 rounded-full text-xl text-chalk ${round}`}>+</button>
    </div>
  )
}
