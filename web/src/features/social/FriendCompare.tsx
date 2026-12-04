import { useState } from 'react'
import { localToday } from '../../shared/dates'
import { LockIcon } from '../../shared/ui/icons'
import { useUserProgress } from './api'
import { weeklyTotals, type WeekTotals } from './compareWeeks'

type Metric = 'volume' | 'records' | 'days'

const METRICS: { id: Metric; label: string; unit: string }[] = [
  { id: 'volume', label: 'Volume', unit: 'tonnes / week' },
  { id: 'records', label: 'PRs', unit: 'records / week' },
  { id: 'days', label: 'Consistency', unit: 'training days / week' },
]

interface FriendCompareProps {
  meId: string
  friendId: string
  friendName: string
}

/**
 * "You vs a friend" (ui-design canvas: Social; FR-20): four weeks of volume or workouts side by side. Both sides come
 * from the progress endpoint, where the backend's privacy Proxy decides what the viewer may see; when the friend
 * keeps workouts private, the card says so instead. PRs are records set that week that still stand; consistency is
 * the number of days with a workout (FR-21).
 */
export function FriendCompare({ meId, friendId, friendName }: FriendCompareProps) {
  const [metric, setMetric] = useState<Metric>('volume')
  const today = localToday()
  const mine = useUserProgress(meId)
  const theirs = useUserProgress(friendId)
  if (mine.isError || theirs.isError) {
    return <p role="alert" className="text-sm text-danger">{(mine.error ?? theirs.error)?.message}</p>
  }
  if (!mine.data || !theirs.data) {
    return <p className="text-sm text-muted">Loading the comparison…</p>
  }
  if (!theirs.data.workouts.visible) {
    return (
      <section aria-label={`Compare with ${friendName}`}
        className="flex h-[316px] flex-col items-center justify-center gap-2.5 rounded-[28px] border-[1.5px] border-dashed border-[#3a3b40] p-6 text-center">
        <span className="flex size-14 items-center justify-center rounded-full bg-surface text-muted"><LockIcon size={22} /></span>
        <b className="text-base">{friendName} keeps workouts private</b>
        <span className="max-w-[260px] text-[13px] leading-normal text-muted">
          Comparison is only available for data your friend shares with friends. You can still invite them to a challenge.
        </span>
      </section>
    )
  }

  const you = weeklyTotals(mine.data.workouts.recent, today)
  const friend = weeklyTotals(theirs.data.workouts.recent, today)
  const value = (week: WeekTotals) => (metric === 'volume' ? week.volumeKg / 1000 : metric === 'records' ? week.records : week.days)
  const total = (weeks: WeekTotals[]) => weeks.reduce((sum, week) => sum + value(week), 0)
  const format = (amount: number) => (metric === 'volume' ? `${amount.toFixed(1)} t` : String(amount))
  const youTotal = total(you)
  const friendTotal = total(friend)
  const max = Math.max(...you.map(value), ...friend.map(value)) || 1
  const unit = METRICS.find((option) => option.id === metric)!.unit

  return (
    <section aria-label={`Compare with ${friendName}`}
      className="flex flex-col gap-3.5 rounded-[28px] bg-[linear-gradient(160deg,#233a0e_0%,#17181b_60%)] p-4">
      <div className="flex items-center justify-between">
        <span className="flex flex-col items-start gap-0.5">
          <span className="text-xs text-[#d4f58e]">You</span>
          <b className="font-display text-[30px] leading-none">{format(youTotal)}</b>
        </span>
        <span className={`inline-flex h-8 items-center rounded-full bg-ground px-3 text-xs font-bold ${
          youTotal >= friendTotal ? 'text-lime' : 'text-[#d9d9d2]'}`}>
          {youTotal >= friendTotal ? 'You lead' : `${friendName} leads`}
        </span>
        <span className="flex flex-col items-end gap-0.5">
          <span className="text-xs text-muted">{friendName}</span>
          <b className="font-display text-[30px] leading-none text-[#d9d9d2]">{format(friendTotal)}</b>
        </span>
      </div>
      <div className="flex gap-1 rounded-[22px] bg-ground/60 p-1" role="group" aria-label="Compare by">
        {METRICS.map((option) => (
          <button key={option.id} type="button" aria-pressed={metric === option.id} onClick={() => setMetric(option.id)}
            className={`h-[34px] flex-1 rounded-full text-xs font-semibold ${
              metric === option.id ? 'bg-chalk text-ground' : 'text-muted'}`}>
            {option.label}
          </button>
        ))}
      </div>
      <div className="flex h-[150px] items-end gap-2.5" role="img"
        aria-label={`Last four weeks of ${METRICS.find((option) => option.id === metric)!.label.toLowerCase()}: you ${format(youTotal)}, ${friendName} ${format(friendTotal)}`}>
        {you.map((week, index) => (
          <div key={week.label} className="flex h-full flex-1 flex-col items-center justify-end gap-1.5">
            <div className="flex h-[124px] w-full items-end gap-[3px]">
              <span className="flex-1 rounded-t-md rounded-b-[3px] bg-lime"
                style={{ height: `${Math.max(3, Math.round((value(week) / max) * 100))}%` }} />
              <span className="flex-1 rounded-t-md rounded-b-[3px] bg-[#6e6f68]"
                style={{ height: `${Math.max(3, Math.round((value(friend[index]) / max) * 100))}%` }} />
            </div>
            <span className={`text-[11px] ${week.label === 'Now' ? 'font-semibold text-chalk' : 'text-muted'}`}>
              {week.label}
            </span>
          </div>
        ))}
      </div>
      <div className="flex gap-3.5 text-[11px] text-muted">
        <span className="inline-flex items-center gap-1.5"><span className="size-2.5 rounded-[3px] bg-lime" />You</span>
        <span className="inline-flex items-center gap-1.5"><span className="size-2.5 rounded-[3px] bg-[#6e6f68]" />{friendName}</span>
        <span className="ml-auto">{unit} · last 4 weeks</span>
      </div>
    </section>
  )
}
