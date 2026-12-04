import { useState } from 'react'
import type { ClientSuggestion, Review, SuggestionReason } from './types'

interface SuggestionRowProps {
  suggestion: ClientSuggestion
  /** The exercise's weight step (e.g. 2.5 kg for a barbell), for the coach's override. */
  weightStepKg: number
  onReview: (review: Review) => void
  reviewing: boolean
}

const REASONS: Record<SuggestionReason, { label: string; className: string }> = {
  INCREASE: { label: 'Increase', className: 'bg-lime/14 text-lime' },
  HOLD: { label: 'Hold', className: 'bg-line text-chalk' },
  DELOAD: { label: 'Deload', className: 'bg-lime/10 text-olive-text' },
  TOO_HARD: { label: 'Too hard', className: 'bg-lime/10 text-olive-text' },
}

const DECISIONS: Record<string, string> = { APPROVED: 'Approved', MODIFIED: 'Modified', BLOCKED: 'Blocked' }

/**
 * One progression suggestion in the coach's queue (ui-design canvas: CoachClients; FR-18): who, which exercise, what
 * the engine proposes and why, and Approve, Modify (the coach's own weight and reps) or Block. After the review the
 * row shows the decision; the backend allows one review, so there is no undo.
 */
export function SuggestionRow({ suggestion, weightStepKg, onReview, reviewing }: SuggestionRowProps) {
  const [editing, setEditing] = useState(false)
  // Weight in steps of the exercise and reps as whole numbers, so the buttons add up exactly.
  const [steps, setSteps] = useState(Math.round(suggestion.proposedWeightKg / weightStepKg))
  const [reps, setReps] = useState(suggestion.proposedReps)
  const name = suggestion.clientEmail.split('@')[0]
  const reason = REASONS[suggestion.reason]
  const decision = DECISIONS[suggestion.status]
  const weightKg = Math.round(steps * weightStepKg * 100) / 100

  return (
    <li className="flex flex-wrap items-center gap-3 rounded-[22px] bg-[#1e1f23] p-3.5">
      <span aria-hidden="true"
        className="flex size-10 shrink-0 items-center justify-center rounded-full bg-line text-[13px] font-semibold text-lime">
        {name.slice(0, 2).toUpperCase()}
      </span>
      <span className="flex min-w-0 flex-[1_1_160px] flex-col gap-[3px]">
        <b className="text-sm">{name} · {suggestion.exerciseName}</b>
        <span className="text-[13px] text-muted">{change(suggestion)}</span>
      </span>
      <span className={`inline-flex h-[26px] items-center rounded-full px-2.5 text-xs font-semibold ${reason.className}`}>
        {reason.label}
      </span>
      {decision ? (
        <span
          className={`inline-flex h-9 items-center rounded-full border px-3.5 text-[13px] font-semibold ${
            suggestion.status === 'BLOCKED' ? 'border-danger/40 text-danger' : 'border-lime/40 text-lime'
          }`}
        >
          {decision}
        </span>
      ) : (
        <span className="flex gap-1.5">
          <button type="button" disabled={reviewing} onClick={() => onReview({ decision: 'APPROVE' })}
            className="h-9 rounded-full bg-lime px-3.5 text-[13px] font-semibold text-ground disabled:opacity-60">
            Approve
          </button>
          <button type="button" disabled={reviewing} aria-expanded={editing} onClick={() => setEditing((open) => !open)}
            className="h-9 rounded-full bg-line px-3.5 text-[13px] disabled:opacity-60">
            Modify
          </button>
          <button type="button" disabled={reviewing} aria-label="Block suggestion" onClick={() => onReview({ decision: 'BLOCK' })}
            className="size-9 rounded-full border border-[#3a3b40] text-base text-danger disabled:opacity-60">
            ×
          </button>
        </span>
      )}
      {editing && !decision && (
        <div className="flex flex-[1_1_100%] flex-wrap items-center gap-2.5 rounded-[18px] border border-lime/35 bg-ground p-3">
          <span className="text-xs text-muted">Coach override</span>
          <span className="flex items-center gap-1.5">
            <SmallButton label="Less weight" onClick={() => setSteps((value) => Math.max(1, value - 1))}>−</SmallButton>
            <output aria-label="Weight" className="min-w-16 text-center text-[15px] font-bold">{weightKg} kg</output>
            <SmallButton label="More weight" onClick={() => setSteps((value) => value + 1)}>+</SmallButton>
          </span>
          <span className="flex items-center gap-1.5">
            <SmallButton label="Fewer reps" onClick={() => setReps((value) => Math.max(1, value - 1))}>−</SmallButton>
            <output aria-label="Reps" className="min-w-[54px] text-center text-[15px] font-bold">× {reps}</output>
            <SmallButton label="More reps" onClick={() => setReps((value) => value + 1)}>+</SmallButton>
          </span>
          <button type="button" disabled={reviewing}
            onClick={() => onReview({ decision: 'MODIFY', weightKg, targetReps: reps })}
            className="ml-auto h-9 rounded-full bg-lime px-4 text-[13px] font-semibold text-ground disabled:opacity-60">
            Save change
          </button>
        </div>
      )}
    </li>
  )
}

function SmallButton({ label, onClick, children }: { label: string; onClick: () => void; children: string }) {
  return (
    <button type="button" aria-label={label} onClick={onClick} className="size-8 rounded-full bg-line text-chalk">
      {children}
    </button>
  )
}

/** What the client will do next time: the engine's numbers, or the coach's after a change, or nothing when blocked. */
function change(suggestion: ClientSuggestion): string {
  switch (suggestion.status) {
    case 'MODIFIED':
      return `Coach set ${suggestion.weightKg} kg × ${suggestion.targetReps}`
    case 'BLOCKED':
      return `Not prefilled · engine proposed ${suggestion.proposedWeightKg} kg × ${suggestion.proposedReps}`
    default:
      return `Next: ${suggestion.proposedWeightKg} kg × ${suggestion.proposedReps}`
  }
}
