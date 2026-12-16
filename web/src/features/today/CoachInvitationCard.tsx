import { UsersIcon } from '../../shared/ui/icons'
import { useAnswerInvitation, useMyCoaches } from './api'

/**
 * A coach's invitation on Today, until the client answers it (decision of week 5: the coach invites, the client
 * accepts; FR-17). Styled like the invitation card of the design's Notifications screen, with Accept and Decline.
 */
export function CoachInvitationCard() {
  const coaches = useMyCoaches()
  const answer = useAnswerInvitation()
  const invitation = coaches.data?.find((link) => link.status === 'PENDING')
  if (!invitation) {
    return null
  }
  const coach = invitation.coachEmail.split('@')[0]
  return (
    <section aria-label="Coach invitation"
      className="flex gap-3 rounded-3xl border border-lime/40 bg-surface p-3.5">
      <span className="flex size-11 shrink-0 items-center justify-center rounded-full bg-lime/10 text-olive-text">
        <UsersIcon />
      </span>
      <div className="flex flex-1 flex-col gap-[3px]">
        <b className="text-sm">Coach invitation</b>
        <span className="text-[13px] leading-[1.4] text-muted">
          {coach} ({invitation.coachEmail}) wants to coach you. If you accept, they see your weight, workouts and
          nutrition, assign your plans and review your suggestions. You can end it at any time on your profile.
        </span>
        {answer.error && <p role="alert" className="text-sm text-danger">{answer.error.message}</p>}
        <span className="mt-1.5 flex gap-2">
          <button type="button" disabled={answer.isPending}
            onClick={() => answer.mutate({ linkId: invitation.id, accept: true })}
            className="h-11 rounded-full bg-lime px-4 text-[13px] font-semibold text-ground disabled:opacity-60">
            Accept
          </button>
          <button type="button" disabled={answer.isPending}
            onClick={() => answer.mutate({ linkId: invitation.id, accept: false })}
            className="h-11 rounded-full border border-[#3a3b40] px-4 text-[13px] disabled:opacity-60">
            Decline
          </button>
        </span>
      </div>
    </section>
  )
}
