import { useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { ClientLayout } from '../../app/ClientLayout'
import { useAuth } from '../../shared/auth/AuthContext'
import { UserPlusIcon } from '../../shared/ui/icons'
import { AddFriendPanel } from './AddFriendPanel'
import { useChallenges, useFriends } from './api'
import { ChallengeRow } from './ChallengeRow'
import { FriendCompare } from './FriendCompare'

/**
 * Social (ui-design canvas: Social; FR-19, FR-20, FR-22): the friends as a row of avatars, the comparison with the one
 * picked, the way to challenge them, and the client's challenges. The add-friend button opens the requests; its badge
 * counts the requests waiting for the client's answer. Cancelled challenges are left out. `?friend=` picks who to
 * compare with, e.g. from a friend's profile.
 */
export function SocialPage() {
  const { session } = useAuth()
  const meId = session?.userId ?? ''
  const friends = useFriends()
  const challenges = useChallenges()
  const [adding, setAdding] = useState(false)
  const [params] = useSearchParams()
  const [picked, setPicked] = useState<string | null>(params.get('friend'))
  const accepted = (friends.data ?? []).filter((friendship) => friendship.status === 'ACCEPTED')
  const requests = (friends.data ?? []).filter((friendship) => friendship.status === 'PENDING')
  const waitingForMe = requests.filter((request) => request.direction === 'RECEIVED').length
  const friend = accepted.find((friendship) => friendship.friendId === picked) ?? accepted[0]
  const friendName = friend ? nameOf(friend.friendEmail) : ''
  const shown = (challenges.data ?? []).filter((challenge) => challenge.status !== 'CANCELLED')

  return (
    <ClientLayout>
      <header className="flex items-center justify-between">
        <h1 className="font-display text-[30px] font-bold tracking-[-0.02em]">Friends</h1>
        <button type="button" aria-expanded={adding} onClick={() => setAdding((open) => !open)}
          aria-label={waitingForMe > 0 ? `Add friend, ${waitingForMe} pending ${waitingForMe === 1 ? 'request' : 'requests'}` : 'Add friend'}
          className="relative flex size-11 items-center justify-center rounded-full bg-lime text-ground">
          <UserPlusIcon size={18} />
          {waitingForMe > 0 && (
            <span className="absolute -top-0.5 -right-0.5 flex h-[18px] min-w-[18px] items-center justify-center rounded-full bg-chalk text-[11px] font-bold text-ground">
              {waitingForMe}
            </span>
          )}
        </button>
      </header>

      {adding && <AddFriendPanel requests={requests} />}
      {friends.isError && <p role="alert" className="text-danger">{friends.error.message}</p>}

      {friends.data && (
        <div className="flex items-start gap-2.5 overflow-x-auto" role="group" aria-label="Friends">
          {accepted.map((friendship) => {
            const on = friendship.friendId === friend?.friendId
            const name = nameOf(friendship.friendEmail)
            return (
              <button key={friendship.id} type="button" aria-pressed={on} aria-label={`Compare with ${name}`}
                onClick={() => setPicked(friendship.friendId)}
                className="flex w-16 shrink-0 flex-col items-center gap-1.5 text-chalk">
                <span className={`flex size-14 rounded-full border-2 p-[3px] ${on ? 'border-lime' : 'border-transparent'}`}>
                  <span className={`flex flex-1 items-center justify-center rounded-full text-sm font-bold ${
                    on ? 'bg-lime text-ground' : 'bg-[#1e1f23] text-chalk'}`}>
                    {name.slice(0, 2).toUpperCase()}
                  </span>
                </span>
                <span className={`max-w-16 truncate text-xs ${on ? 'font-semibold text-chalk' : 'text-muted'}`}>{name}</span>
              </button>
            )
          })}
          <button type="button" onClick={() => setAdding(true)}
            className="flex w-16 shrink-0 flex-col items-center gap-1.5 text-muted">
            <span className="flex size-14 items-center justify-center rounded-full border-[1.5px] border-dashed border-[#3a3b40] text-[22px]">+</span>
            <span className="text-xs">Invite</span>
          </button>
        </div>
      )}

      {friends.data && !friend && (
        <p className="rounded-[28px] bg-surface p-5 text-sm text-muted">
          Add a friend by email to compare your training and challenge each other.
        </p>
      )}
      {friend && (
        <>
          <FriendCompare key={friend.friendId} meId={meId} friendId={friend.friendId} friendName={friendName} />
          <div className="flex gap-2">
            <Link to={`/social/friends/${friend.friendId}`}
              className="flex h-12 flex-1 items-center justify-center rounded-full border-[1.5px] border-[#3a3b40] text-sm font-semibold text-chalk">
              View profile
            </Link>
            <Link to={`/challenges/new?friend=${friend.friendId}`}
              className="flex h-12 flex-1 items-center justify-center rounded-full bg-chalk text-sm font-semibold text-ground">
              Challenge {friendName}
            </Link>
          </div>
        </>
      )}

      {challenges.isError && <p role="alert" className="text-danger">{challenges.error.message}</p>}
      {shown.length > 0 && (
        <section aria-labelledby="challenges-title" className="flex flex-col gap-2">
          <h2 id="challenges-title" className="text-base font-semibold">Challenges</h2>
          {shown.map((challenge) => <ChallengeRow key={challenge.id} challenge={challenge} meId={meId} />)}
        </section>
      )}
    </ClientLayout>
  )
}

/** The part of the email before "@": the backend keeps no display names. */
function nameOf(email: string): string {
  return email.split('@')[0]
}
