import { Link, useNavigate, useParams } from 'react-router'
import { ClientLayout } from '../../app/ClientLayout'
import { useAuth } from '../../shared/auth/AuthContext'
import { daysBetween, localToday, shortDay } from '../../shared/dates'
import { BackIcon } from '../../shared/ui/icons'
import { useStartWorkout } from '../training/api'
import { useCancelChallenge, useChallenges, useFriends, useInviteToChallenge, useJoinChallenge } from './api'
import { challengeTitle, leaderboard, STATUS_LABELS } from './challengeText'
import { ChallengeStepper } from './ChallengeStepper'
import type { Challenge } from './types'

/**
 * One challenge (ui-design canvas: Challenge; FR-22): the goal, its stage in the life cycle, the client's progress
 * (a cell per workout of the goal), the leaderboard, and what the client can do in this stage: join an invitation,
 * invite friends or cancel before it starts (creator), start a workout while it runs. The backend has no "leave",
 * so the design's Leave button is left out. The backend has no single-challenge endpoint; the list holds it.
 */
export function ChallengeDetailPage() {
  const { challengeId = '' } = useParams()
  const challenges = useChallenges()
  const challenge = challenges.data?.find((found) => found.id === challengeId)
  return (
    <ClientLayout nav={false}>
      {challenges.isPending && <p className="text-muted">Loading the challenge…</p>}
      {challenges.isError && <p role="alert" className="text-danger">{challenges.error.message}</p>}
      {challenges.data && !challenge && (
        <p className="text-muted">There is no such challenge for you. <Link to="/social" className="text-lime">Back to Social</Link></p>
      )}
      {challenge && <ChallengeView challenge={challenge} />}
    </ClientLayout>
  )
}

function ChallengeView({ challenge }: { challenge: Challenge }) {
  const { session } = useAuth()
  const meId = session?.userId ?? ''
  const today = localToday()
  const me = challenge.participants.find((participant) => participant.userId === meId)
  const isCreator = challenge.creatorId === meId
  const open = challenge.status === 'DRAFT' || challenge.status === 'INVITING'
  const { joined, invited } = leaderboard(challenge)
  const done = me?.workouts ?? 0
  const share = Math.min(100, Math.round((done / challenge.workouts) * 100))

  return (
    <>
      <div className="-mx-4 -mt-6 flex flex-col gap-4 bg-[linear-gradient(180deg,#3d5a0f_0%,#1c2a0a_60%,#0f1012_100%)] px-4 pt-6 pb-5">
        <div className="flex items-center justify-between">
          <Link to="/social" aria-label="Back" className="flex size-11 items-center justify-center rounded-full bg-white/12 text-chalk">
            <BackIcon size={18} />
          </Link>
          <span className={`inline-flex h-8 items-center gap-1.5 rounded-full px-3 text-xs font-bold ${
            challenge.status === 'CANCELLED' ? 'bg-danger/20 text-danger' : 'bg-lime text-ground'}`}>
            <span aria-hidden="true" className="size-1.5 rounded-full bg-current" />
            {STATUS_LABELS[challenge.status].toUpperCase()}
          </span>
        </div>
        <div className="flex flex-col gap-1.5">
          <span className="text-xs tracking-[0.08em] text-[#d4f58e] uppercase">
            {shortDay(challenge.startDate)} – {shortDay(challenge.endDate)} · {joined.length} {joined.length === 1 ? 'person' : 'people'}
          </span>
          <h1 className="font-display text-4xl leading-none font-extrabold tracking-[-0.03em]">{challengeTitle(challenge)}</h1>
        </div>
        <ChallengeStepper status={challenge.status} />
      </div>

      {me?.status === 'JOINED' && (
        <section aria-label="Your progress" className="flex flex-col gap-3 rounded-[28px] bg-surface p-4">
          <div className="flex items-end justify-between">
            <span className="flex flex-col">
              <span className="text-[13px] text-muted">
                {me.reachedGoal ? 'Goal reached!' : `You’re ${share}% there`}
              </span>
              <b className="font-display text-[30px]">{done}<span className="text-base text-muted"> / {challenge.workouts}</span></b>
            </span>
            <span className="text-xs text-muted">{timeNote(challenge, today)}</span>
          </div>
          <div aria-hidden="true" className="grid grid-cols-[repeat(15,minmax(0,1fr))] gap-1">
            {Array.from({ length: challenge.workouts }, (_, index) => (
              <span key={index} className={`h-3.5 rounded ${index < done ? 'bg-lime' : 'bg-[#1f2023]'}`} />
            ))}
          </div>
        </section>
      )}

      <div className="flex items-baseline justify-between">
        <h2 className="text-base font-semibold">Leaderboard</h2>
        <span className="text-xs text-muted">Ends automatically {shortDay(challenge.endDate)}</span>
      </div>
      <ol aria-label="Leaderboard" className="flex flex-col gap-1.5">
        {joined.map((participant, index) => {
          const isMe = participant.userId === meId
          const name = isMe ? 'You' : participant.email.split('@')[0]
          return (
            <li key={participant.userId}
              className={`flex h-14 items-center gap-3 rounded-[22px] px-3.5 ${isMe ? 'bg-lime text-ground' : 'bg-surface'}`}>
              <b className={`w-[18px] ${isMe ? '' : index === 0 ? 'text-lime' : 'text-muted'}`}>{index + 1}</b>
              <span aria-hidden="true" className={`flex size-[34px] items-center justify-center rounded-full text-xs font-semibold ${
                isMe ? 'bg-ground text-lime' : 'bg-line text-olive-text'}`}>
                {participant.email.slice(0, 2).toUpperCase()}
              </span>
              <span className={`flex-1 text-sm ${isMe ? 'font-semibold' : ''}`}>{name}</span>
              <b className="text-sm">{participant.workouts} / {challenge.workouts}</b>
            </li>
          )
        })}
        {invited.map((participant) => (
          <li key={participant.userId} className="flex h-14 items-center gap-3 rounded-[22px] border border-dashed border-line px-3.5 text-muted">
            <span className="w-[18px]">·</span>
            <span className="flex-1 text-sm">{participant.userId === meId ? 'You' : participant.email.split('@')[0]}</span>
            <span className="text-xs">Invited</span>
          </li>
        ))}
      </ol>

      {isCreator && open && <InviteMore challenge={challenge} />}
      <Actions challenge={challenge} invitedMe={me?.status === 'INVITED'} joinedMe={me?.status === 'JOINED'}
        isCreator={isCreator} />
    </>
  )
}

/** "18 days left" while it runs, "Starts in 2 days" before, "Ended Tue 29 Dec" after. */
function timeNote(challenge: Challenge, today: string): string {
  if (challenge.status === 'ACTIVE') {
    const left = daysBetween(today, challenge.endDate) + 1
    return `${left} ${left === 1 ? 'day' : 'days'} left`
  }
  if (challenge.status === 'FINISHED') {
    return `Ended ${shortDay(challenge.endDate)}`
  }
  const until = daysBetween(today, challenge.startDate)
  return until <= 0 ? 'Starts today' : `Starts in ${until} ${until === 1 ? 'day' : 'days'}`
}

/** The creator's friends who are not in the challenge yet, each with Invite (only before it starts). */
function InviteMore({ challenge }: { challenge: Challenge }) {
  const friends = useFriends()
  const invite = useInviteToChallenge(challenge.id)
  const inChallenge = new Set(challenge.participants.map((participant) => participant.userId))
  const others = (friends.data ?? []).filter((friendship) => friendship.status === 'ACCEPTED'
    && !inChallenge.has(friendship.friendId))
  if (others.length === 0) {
    return null
  }
  return (
    <section aria-label="Invite friends" className="flex flex-col gap-2">
      <span className="text-xs tracking-[0.08em] text-muted uppercase">Invite friends</span>
      {invite.error && <p role="alert" className="text-sm text-danger">{invite.error.message}</p>}
      {others.map((friendship) => (
        <div key={friendship.id} className="flex items-center gap-3 rounded-full bg-surface py-1.5 pr-1.5 pl-4">
          <span className="flex-1 truncate text-sm">{friendship.friendEmail.split('@')[0]}</span>
          <button type="button" disabled={invite.isPending} onClick={() => invite.mutate(friendship.friendId)}
            className="h-11 rounded-full bg-lime px-4 text-[13px] font-semibold text-ground disabled:opacity-60">
            Invite
          </button>
        </div>
      ))}
    </section>
  )
}

interface ActionsProps {
  challenge: Challenge
  invitedMe: boolean
  joinedMe: boolean
  isCreator: boolean
}

/** What the client can do in this stage; the backend's State pattern refuses anything else with a clear reason. */
function Actions({ challenge, invitedMe, joinedMe, isCreator }: ActionsProps) {
  const navigate = useNavigate()
  const join = useJoinChallenge(challenge.id)
  const cancel = useCancelChallenge(challenge.id)
  const start = useStartWorkout()
  const open = challenge.status === 'DRAFT' || challenge.status === 'INVITING'
  const error = join.error ?? cancel.error ?? start.error
  return (
    <div className="mt-auto flex flex-col gap-2">
      {error && <p role="alert" className="text-sm text-danger">{error.message}</p>}
      <div className="flex gap-2.5">
        {isCreator && open && (
          <button type="button" disabled={cancel.isPending} onClick={() => cancel.mutate()}
            className="h-[52px] flex-1 rounded-full border-[1.5px] border-[#3a3b40] text-[15px] font-semibold disabled:opacity-60">
            Cancel challenge
          </button>
        )}
        {invitedMe && challenge.status === 'INVITING' && (
          <button type="button" disabled={join.isPending} onClick={() => join.mutate()}
            className="h-[52px] flex-[2] rounded-full bg-lime text-[15px] font-semibold text-ground disabled:opacity-60">
            Join challenge
          </button>
        )}
        {joinedMe && challenge.status === 'ACTIVE' && (
          <button type="button" disabled={start.isPending}
            onClick={() => start.mutate(undefined, { onSuccess: (workout) => navigate(`/workouts/${workout.id}`) })}
            className="h-[52px] flex-[2] rounded-full bg-lime text-[15px] font-semibold text-ground disabled:opacity-60">
            Start a workout
          </button>
        )}
      </div>
    </div>
  )
}
