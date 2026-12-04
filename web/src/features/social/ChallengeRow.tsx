import { Link } from 'react-router'
import { challengeTitle, leaderboard, STATUS_LABELS } from './challengeText'
import type { Challenge } from './types'

/**
 * A challenge on the Social screen (ui-design canvas: Social): the client's place, the goal, their progress bar and
 * count. An invitation shows "Invited"; a challenge that has not started shows its stage.
 */
export function ChallengeRow({ challenge, meId }: { challenge: Challenge; meId: string }) {
  const me = challenge.participants.find((participant) => participant.userId === meId)
  const { joined } = leaderboard(challenge)
  const place = joined.findIndex((participant) => participant.userId === meId) + 1
  const done = me?.workouts ?? 0
  const invited = me?.status === 'INVITED'
  return (
    <Link to={`/challenges/${challenge.id}`}
      className="flex items-center gap-3 rounded-3xl bg-surface px-3 py-2.5 text-chalk">
      <span className={`font-display flex size-10 shrink-0 items-center justify-center rounded-full text-[15px] font-extrabold ${
        invited ? 'bg-line text-lime' : 'bg-lime text-ground'}`}>
        {invited || place === 0 ? '·' : `#${place}`}
      </span>
      <span className="flex min-w-0 flex-1 flex-col gap-1">
        <b className="text-sm">{challengeTitle(challenge)}</b>
        {challenge.status === 'ACTIVE' || challenge.status === 'FINISHED' ? (
          <span className="block h-[5px] rounded-full bg-line">
            <span className="block h-[5px] rounded-full bg-lime"
              style={{ width: `${Math.min(100, (done / challenge.workouts) * 100)}%` }} />
          </span>
        ) : (
          <span className="text-xs text-muted">{invited ? 'Invited · tap to join' : STATUS_LABELS[challenge.status]}</span>
        )}
      </span>
      <span className="text-xs text-muted">
        {challenge.status === 'ACTIVE' || challenge.status === 'FINISHED' ? `${done}/${challenge.workouts}` : STATUS_LABELS[challenge.status]}
      </span>
    </Link>
  )
}
