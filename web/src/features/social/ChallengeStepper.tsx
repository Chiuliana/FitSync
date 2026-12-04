import type { ChallengeStatus } from './types'

const STAGES: { status: ChallengeStatus; label: string }[] = [
  { status: 'DRAFT', label: 'Draft' },
  { status: 'INVITING', label: 'Inviting' },
  { status: 'ACTIVE', label: 'Active' },
  { status: 'FINISHED', label: 'Finished' },
]

/**
 * The challenge's life cycle as the design draws it (ui-design canvas: Challenge): Draft — Inviting — Active —
 * Finished, the current stage light, the stages passed dim, the ones to come dashed. These are the states of the
 * backend's State pattern (FR-22); a cancelled challenge shows Cancelled in place of what it never reached.
 */
export function ChallengeStepper({ status }: { status: ChallengeStatus }) {
  const current = STAGES.findIndex((stage) => stage.status === status)
  return (
    <ol aria-label="Challenge stages" className="flex flex-wrap items-center gap-1.5 text-[11px]">
      {STAGES.map((stage, index) => {
        const cancelledHere = status === 'CANCELLED' && index === STAGES.length - 1
        const className =
          index === current
            ? 'bg-chalk font-semibold text-ground'
            : cancelledHere
              ? 'border border-danger/60 text-danger'
              : current === -1 || index > current
                ? 'border border-dashed border-[#5a5b60] text-muted'
                : 'bg-white/12 text-[#d4d4ce]'
        return (
          <li key={stage.status} aria-current={index === current ? 'step' : undefined} className="flex items-center gap-1.5">
            {index > 0 && <span aria-hidden="true" className="text-[#8a8a83]">—</span>}
            <span className={`inline-flex h-[26px] items-center rounded-full px-2.5 ${className}`}>
              {cancelledHere ? 'Cancelled' : stage.label}
            </span>
          </li>
        )
      })}
    </ol>
  )
}
