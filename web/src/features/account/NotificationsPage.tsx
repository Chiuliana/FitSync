import { useState, type ReactNode } from 'react'
import { Link, useNavigate } from 'react-router'
import { ClientLayout } from '../../app/ClientLayout'
import { localToday } from '../../shared/dates'
import { ArrowUpIcon, BackIcon, CalendarIcon, FlagIcon, TrophyIcon } from '../../shared/ui/icons'
import { useMarkRead, useNotifications } from './api'
import type { AppNotification, NotificationType } from './types'

type Filter = 'ALL' | 'TRAINING' | 'COACH' | 'SOCIAL'

const FILTERS: { filter: Filter; label: string }[] = [
  { filter: 'ALL', label: 'All' },
  { filter: 'TRAINING', label: 'Training' },
  { filter: 'COACH', label: 'Coach' },
  { filter: 'SOCIAL', label: 'Social' },
]

/** Which filter each type belongs to, its icon and where tapping it leads. */
const TYPES: Record<NotificationType, { filter: Filter; icon: ReactNode; iconClass: string; to: string }> = {
  PERSONAL_RECORD: { filter: 'TRAINING', icon: <TrophyIcon />, iconClass: 'bg-lime/14 text-lime', to: '/' },
  PROGRESSION_SUGGESTION: { filter: 'TRAINING', icon: <ArrowUpIcon />, iconClass: 'bg-lime text-ground', to: '/' },
  NEW_PLAN: { filter: 'COACH', icon: <CalendarIcon />, iconClass: 'bg-line text-chalk', to: '/' },
  CHALLENGE_INVITATION: { filter: 'SOCIAL', icon: <FlagIcon />, iconClass: 'bg-lime/10 text-olive-text', to: '/social' },
  CHALLENGE_FINISHED: { filter: 'SOCIAL', icon: <FlagIcon />, iconClass: 'bg-lime/10 text-olive-text', to: '/social' },
}

/**
 * Notifications (ui-design canvas: Notifications; FR-24): the latest 50, filtered by kind and grouped into today and
 * earlier; unread ones have a lime border. Opening one marks it read and goes to where it belongs; "Mark all read"
 * marks the rest. Preferences lead to the profile, where the channels are shown.
 */
export function NotificationsPage() {
  const notifications = useNotifications()
  const markRead = useMarkRead()
  const navigate = useNavigate()
  const [filter, setFilter] = useState<Filter>('ALL')
  const today = localToday()
  const shown = (notifications.data ?? []).filter((item) => filter === 'ALL' || TYPES[item.type].filter === filter)
  const unread = (notifications.data ?? []).filter((item) => !item.read)
  const todays = shown.filter((item) => localToday(new Date(item.createdAt)) === today)
  const earlier = shown.filter((item) => localToday(new Date(item.createdAt)) !== today)

  function open(item: AppNotification) {
    if (!item.read) {
      markRead.mutate([item.id])
    }
    navigate(TYPES[item.type].to)
  }

  return (
    <ClientLayout>
      <div className="flex items-center justify-between">
        <Link to="/" aria-label="Back to today" className="flex size-11 items-center justify-center rounded-full bg-surface text-chalk">
          <BackIcon size={18} />
        </Link>
        <Link to="/me" className="inline-flex h-9 items-center rounded-full bg-surface px-3.5 text-[13px]">Preferences</Link>
      </div>
      <div className="flex items-baseline justify-between">
        <h1 className="font-display text-[30px] font-bold tracking-[-0.02em]">Notifications</h1>
        <button type="button" disabled={unread.length === 0 || markRead.isPending}
          onClick={() => markRead.mutate(unread.map((item) => item.id))}
          className="text-[13px] text-lime disabled:text-muted">
          Mark all read
        </button>
      </div>
      <div role="group" aria-label="Show" className="flex gap-2">
        {FILTERS.map((option) => (
          <button key={option.filter} type="button" aria-pressed={filter === option.filter}
            onClick={() => setFilter(option.filter)}
            className={`h-[34px] rounded-full px-3.5 text-[13px] ${
              filter === option.filter ? 'bg-chalk font-semibold text-ground' : 'bg-surface'}`}>
            {option.label}
          </button>
        ))}
      </div>

      {notifications.isPending && <p className="text-muted">Loading…</p>}
      {notifications.isError && <p role="alert" className="text-danger">{notifications.error.message}</p>}
      {notifications.data && shown.length === 0 && <p className="text-sm text-muted">Nothing here yet.</p>}
      <Group title="Today" items={todays} today onOpen={open} />
      <Group title="Earlier" items={earlier} today={false} onOpen={open} />
    </ClientLayout>
  )
}

interface GroupProps {
  title: string
  items: AppNotification[]
  today: boolean
  onOpen: (item: AppNotification) => void
}

function Group({ title, items, today, onOpen }: GroupProps) {
  if (items.length === 0) {
    return null
  }
  return (
    <section aria-label={title} className="flex flex-col gap-2">
      <h2 className="text-xs tracking-[0.08em] text-muted uppercase">{title}</h2>
      <ul className="flex flex-col gap-2">
        {items.map((item) => {
          const type = TYPES[item.type]
          return (
            <li key={item.id}>
              <button type="button" onClick={() => onOpen(item)}
                className={`flex w-full gap-3 rounded-3xl p-3.5 text-left ${today ? 'bg-surface' : 'bg-surface-2'} ${
                  item.read ? 'border border-transparent' : 'border border-lime/40'}`}>
                <span aria-hidden="true" className={`flex size-11 flex-none items-center justify-center rounded-full ${type.iconClass}`}>
                  {type.icon}
                </span>
                <span className="flex flex-1 flex-col gap-[3px]">
                  <b className="text-sm">{item.title}</b>
                  <span className="text-[13px] leading-[1.4] text-muted">{item.body}</span>
                  {!item.read && <span className="sr-only">Unread</span>}
                </span>
                <span className="text-xs text-muted">{when(item.createdAt, today)}</span>
              </button>
            </li>
          )
        })}
      </ul>
    </section>
  )
}

/** "18:02" today, "Mon" in the last week, "28 Nov" before. */
function when(createdAt: string, today: boolean): string {
  const date = new Date(createdAt)
  if (today) {
    return date.toLocaleTimeString('en-GB', { hour: '2-digit', minute: '2-digit' })
  }
  const days = (Date.now() - date.getTime()) / 86_400_000
  return days < 7
    ? date.toLocaleDateString('en-GB', { weekday: 'short' })
    : date.toLocaleDateString('en-GB', { day: 'numeric', month: 'short' })
}
