import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { ClientLayout } from '../../app/ClientLayout'
import { daysAgo, localToday } from '../../shared/dates'
import { BackIcon, DumbbellIcon, LockIcon } from '../../shared/ui/icons'
import { volume } from '../reports/reportMaths'
import { useBlock, useFriends, useUserProgress } from './api'
import { friendStats } from './friendStats'

/**
 * A friend's profile (ui-design canvas: FriendProfile; FR-19, FR-20): their last 30 days, what they share with friends
 * and what they keep private. Everything comes from the progress endpoint, where the backend's privacy Proxy leaves
 * out each part the owner does not share. Photos are future work (Media). The client may block the friend (FR-19):
 * that ends the friendship, after a confirmation.
 */
export function FriendProfilePage() {
  const { friendId = '' } = useParams()
  const today = localToday()
  const friends = useFriends()
  const progress = useUserProgress(friendId)
  const friendship = friends.data?.find((entry) => entry.friendId === friendId && entry.status === 'ACCEPTED')
  const name = friendship ? friendship.friendEmail.split('@')[0] : 'Unknown'
  const workouts = progress.data?.workouts
  const weight = progress.data?.weight
  const stats = workouts?.visible ? friendStats(workouts.recent, today) : null
  const hidden = [
    ...(weight && !weight.visible ? ['Weight'] : []),
    ...(workouts && !workouts.visible ? ['Workouts'] : []),
    'Photos',
  ]

  return (
    <ClientLayout nav={false}>
      <div aria-hidden="true" className="pointer-events-none absolute inset-x-0 top-0 h-60 bg-[radial-gradient(80%_100%_at_50%_0%,#2a4a0e_0%,#0f1012_75%)]" />
      <header className="relative flex">
        <Link to="/social" aria-label="Back to friends" className="flex size-11 items-center justify-center rounded-full bg-chalk/8 text-chalk">
          <BackIcon size={18} />
        </Link>
      </header>

      <div className="relative flex flex-col items-center gap-2">
        <span aria-hidden="true" className="font-display flex size-[84px] items-center justify-center rounded-full bg-lime text-[28px] font-extrabold text-ground">
          {name.slice(0, 2).toUpperCase()}
        </span>
        <h1 className="font-display text-[26px] font-bold">{name}</h1>
        <span className="text-[13px] text-muted">{friendship ? 'Friend' : friends.data ? 'Not in your friends' : ''}</span>
      </div>

      {progress.isError && <p role="alert" className="relative text-danger">{progress.error.message}</p>}
      {progress.isPending && <p className="relative text-muted">Loading…</p>}

      {stats && (
        <section aria-label="Last 30 days" className="relative grid grid-cols-2 gap-2">
          <Stat value={String(stats.workouts)} label="workouts / 30 days" />
          <Stat value={volume(stats.volumeKg)} label="volume / 30 days" highlight />
          <Stat value={String(stats.records)} label="PRs / 30 days" />
          <Stat value={`${stats.activeWeeks} / 4`} label="active weeks" />
        </section>
      )}

      {progress.data && (
        <section aria-label="Shared with friends" className="relative flex flex-col gap-2">
          <span className="text-xs tracking-[0.08em] text-muted uppercase">Shared with friends</span>
          {weight?.visible && weight.latest && (
            <div className="flex items-center gap-3 rounded-[22px] bg-surface px-3.5 py-3">
              <span className="flex flex-1 flex-col gap-0.5">
                <b className="text-sm">Weight · {weight.latest.average7dKg} kg</b>
                <span className="text-xs text-muted">7-day average · weighed {daysAgo(weight.latest.date, today).toLowerCase()}</span>
              </span>
            </div>
          )}
          {workouts?.visible && workouts.recent.slice(0, 5).map((workout) => (
            <div key={workout.id} className="flex items-center gap-3 rounded-[22px] bg-surface px-3.5 py-3">
              <span aria-hidden="true" className="flex size-11 items-center justify-center rounded-[14px] bg-[#22301a] text-lime">
                <DumbbellIcon size={20} />
              </span>
              <span className="flex flex-1 flex-col gap-0.5">
                <b className="text-sm">Workout · {daysAgo(workout.completedAt, today)}</b>
                <span className="text-xs text-muted">{volume(workout.volumeKg)} volume</span>
              </span>
            </div>
          ))}
          {workouts?.visible && workouts.recent.length === 0 && (
            <p className="text-sm text-muted">No workouts in the last 30 days.</p>
          )}
          {!weight?.visible && !workouts?.visible && (
            <p className="text-sm text-muted">{name} shares nothing with friends yet.</p>
          )}
        </section>
      )}

      {progress.data && (
        <section aria-label="Not shared" className="relative flex flex-col gap-2">
          <span className="text-xs tracking-[0.08em] text-muted uppercase">Not shared</span>
          <div className="grid grid-cols-3 gap-2">
            {hidden.map((part) => (
              <div key={part}
                className="flex h-16 flex-col items-center justify-center gap-1 rounded-[20px] border-[1.5px] border-dashed border-[#3a3b40] text-xs text-muted">
                <LockIcon size={16} />{part === 'Photos' ? 'Photos · later' : part}
              </div>
            ))}
          </div>
        </section>
      )}

      {friendship && (
        <div className="relative mt-auto flex gap-2.5">
          <Link to={`/social?friend=${friendId}`}
            className="flex h-[54px] flex-1 items-center justify-center rounded-full border-[1.5px] border-[#3a3b40] text-[15px] font-semibold text-chalk">
            Compare
          </Link>
          <Link to={`/challenges/new?friend=${friendId}`}
            className="flex h-[54px] flex-1 items-center justify-center rounded-full bg-lime text-[15px] font-bold text-ground">
            Challenge {name}
          </Link>
        </div>
      )}
      {friendship && <BlockButton userId={friendId} name={name} />}
    </ClientLayout>
  )
}

/** Blocks the friend after a second tap (FR-19), then goes back to Social. */
function BlockButton({ userId, name }: { userId: string; name: string }) {
  const [asking, setAsking] = useState(false)
  const block = useBlock()
  const navigate = useNavigate()
  if (!asking) {
    return (
      <button type="button" onClick={() => setAsking(true)} className="h-11 text-sm text-danger">Block {name}</button>
    )
  }
  return (
    <div role="alertdialog" aria-label={`Block ${name}?`} className="flex flex-col gap-2.5 rounded-3xl border border-danger/40 bg-surface p-3.5">
      <p className="text-sm">Block {name}? You stop being friends, and neither of you can see the other’s progress or send a friend request. You also leave each other’s challenges that have not started.</p>
      {block.error && <p role="alert" className="text-sm text-danger">{block.error.message}</p>}
      <div className="flex gap-2">
        <button type="button" onClick={() => setAsking(false)} className="h-11 flex-1 rounded-full bg-line text-sm">Cancel</button>
        <button type="button" disabled={block.isPending}
          onClick={() => block.mutate({ userId, block: true }, { onSuccess: () => navigate('/social') })}
          className="h-11 flex-1 rounded-full bg-danger text-sm font-semibold text-ground disabled:opacity-60">Block</button>
      </div>
    </div>
  )
}

function Stat({ value, label, highlight }: { value: string; label: string; highlight?: boolean }) {
  return (
    <div className="flex flex-col items-center gap-0.5 rounded-[20px] bg-surface p-3">
      <b className={`font-display text-[22px] ${highlight ? 'text-lime' : ''}`}>{value}</b>
      <span className="text-center text-[11px] text-muted">{label}</span>
    </div>
  )
}
