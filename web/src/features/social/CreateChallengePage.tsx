import { useState, type ReactNode } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { ClientLayout } from '../../app/ClientLayout'
import { addDays, localToday, shortDay } from '../../shared/dates'
import { CloseIcon } from '../../shared/ui/icons'
import { useCreateChallenge, useFriends } from './api'

const DURATIONS = [7, 14, 30, 60]
/** The backend's limits for a goal (FR-22). */
const MIN_WORKOUTS = 1
const MAX_WORKOUTS = 100

/**
 * New challenge (ui-design canvas: CreateChallenge; FR-22): the goal in workouts, the duration, the start day and the
 * friends to invite. Creating makes a draft and sends the invitations; the backend's State pattern then moves it to
 * Inviting. The design's Volume and Streak types are left out: the backend has only workout challenges. The start is
 * tomorrow at the earliest, so friends have time to join before it begins.
 */
export function CreateChallengePage() {
  const today = localToday()
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const friends = useFriends()
  const create = useCreateChallenge()
  const [workouts, setWorkouts] = useState(12)
  const [days, setDays] = useState(30)
  const starts = startOptions(today)
  const [startDate, setStartDate] = useState(starts[0].date)
  const [chosen, setChosen] = useState<Set<string>>(() => new Set(params.get('friend') ? [params.get('friend')!] : []))
  const accepted = (friends.data ?? []).filter((friendship) => friendship.status === 'ACCEPTED')
  const toggle = (friendId: string) =>
    setChosen((current) => {
      const next = new Set(current)
      if (next.has(friendId)) {
        next.delete(friendId)
      } else {
        next.add(friendId)
      }
      return next
    })

  return (
    <ClientLayout nav={false}>
      <header className="flex items-center gap-3">
        <Link to="/social" aria-label="Close" className="flex size-11 items-center justify-center rounded-full bg-surface text-chalk">
          <CloseIcon size={18} />
        </Link>
        <h1 className="font-display flex-1 text-2xl font-bold">New challenge</h1>
        <span className="inline-flex h-7 items-center rounded-full bg-line px-2.5 text-xs">Draft</span>
      </header>

      <section aria-label="Goal"
        className="flex flex-col items-center gap-2.5 rounded-[28px] bg-[radial-gradient(90%_100%_at_50%_100%,#233d0d_0%,#17181b_70%)] p-[18px]">
        <span className="text-[13px] text-muted">Goal</span>
        <div className="flex items-center gap-[18px]">
          <button type="button" aria-label="Lower goal" disabled={workouts <= MIN_WORKOUTS}
            onClick={() => setWorkouts((value) => Math.max(MIN_WORKOUTS, value - 1))}
            className="size-[52px] rounded-full bg-line text-[22px] text-chalk disabled:opacity-40">−</button>
          <output aria-label="Workouts" className="font-display min-w-[90px] text-center text-[56px] leading-none font-extrabold">
            {workouts}
          </output>
          <button type="button" aria-label="Raise goal" disabled={workouts >= MAX_WORKOUTS}
            onClick={() => setWorkouts((value) => Math.min(MAX_WORKOUTS, value + 1))}
            className="size-[52px] rounded-full bg-line text-[22px] text-chalk disabled:opacity-40">+</button>
        </div>
        <span className="text-sm font-semibold text-[#d4f58e]">
          {workouts} {workouts === 1 ? 'workout' : 'workouts'} in {days} days
        </span>
      </section>

      <Choice label={`Duration · starts ${shortDay(startDate)}`}>
        {DURATIONS.map((option) => (
          <ChoiceButton key={option} on={option === days} onClick={() => setDays(option)}>{option} days</ChoiceButton>
        ))}
      </Choice>
      <Choice label="Start">
        {starts.map((option) => (
          <ChoiceButton key={option.date} on={option.date === startDate} onClick={() => setStartDate(option.date)}>
            {option.label}
          </ChoiceButton>
        ))}
      </Choice>

      <div className="flex flex-col gap-2">
        <span className="text-xs tracking-[0.08em] text-muted uppercase">Invite friends · {chosen.size} selected</span>
        {friends.data && accepted.length === 0 && (
          <p className="text-sm text-muted">No friends yet: add one on the Social screen first.</p>
        )}
        {accepted.map((friendship) => {
          const on = chosen.has(friendship.friendId)
          const name = friendship.friendEmail.split('@')[0]
          return (
            <button key={friendship.id} type="button" aria-pressed={on} onClick={() => toggle(friendship.friendId)}
              className="flex h-[52px] w-full items-center gap-3 rounded-full bg-surface pr-2 pl-2.5 text-chalk">
              <span aria-hidden="true" className="flex size-9 items-center justify-center rounded-full bg-line text-xs font-bold">
                {name.slice(0, 2).toUpperCase()}
              </span>
              <span className="flex-1 text-left text-sm">{name}</span>
              <span aria-hidden="true" className={`flex size-9 items-center justify-center rounded-full font-bold ${
                on ? 'bg-lime text-ground' : 'border-[1.5px] border-[#3a3b40]'}`}>
                {on ? '✓' : ''}
              </span>
            </button>
          )
        })}
      </div>

      {create.error && <p role="alert" className="text-sm text-danger">{create.error.message}</p>}
      <button type="button" disabled={create.isPending}
        onClick={() => create.mutate({ workouts, days, startDate, friendIds: [...chosen] }, {
          onSuccess: (challenge) => navigate(`/challenges/${challenge.id}`),
        })}
        className="mt-auto h-[58px] rounded-full bg-lime text-base font-bold text-ground disabled:opacity-60">
        {chosen.size > 0 ? 'Create & send invites' : 'Create challenge'}
      </button>
    </ClientLayout>
  )
}

/** Tomorrow, and next Monday when that is another day: a week that starts on Monday is easy to follow. */
function startOptions(today: string): { date: string; label: string }[] {
  const tomorrow = addDays(today, 1)
  const [year, month, date] = today.split('-').map(Number)
  const daysToMonday = ((8 - new Date(year, month - 1, date).getDay()) % 7) || 7
  const monday = addDays(today, daysToMonday)
  const options = [{ date: tomorrow, label: 'Tomorrow' }]
  if (monday !== tomorrow) {
    options.push({ date: monday, label: `Next ${shortDay(monday)}` })
  }
  return options
}

function Choice({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div className="flex flex-col gap-2" role="group" aria-label={label}>
      <span className="text-xs tracking-[0.08em] text-muted uppercase">{label}</span>
      <div className="flex gap-1.5">{children}</div>
    </div>
  )
}

function ChoiceButton({ on, onClick, children }: { on: boolean; onClick: () => void; children: ReactNode }) {
  return (
    <button type="button" aria-pressed={on} onClick={onClick}
      className={`h-10 flex-1 rounded-full text-[13px] font-semibold ${on ? 'bg-chalk text-ground' : 'bg-surface text-[#d4d4ce]'}`}>
      {children}
    </button>
  )
}
