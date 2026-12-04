import { Link } from 'react-router'
import { useAuth } from '../../shared/auth/AuthContext'
import { greeting } from '../../shared/dates'
import { BellIcon } from '../../shared/ui/icons'
import { useUnreadCount } from './api'

/**
 * The top of Today (ui-design canvas: Dashboard): avatar, greeting and name, and the notifications bell. The backend
 * keeps no display name, so the name is the part of the email before "@". The avatar opens the profile (where the
 * client signs out); the bell opens the notifications and shows a dot while some are unread (FR-24).
 */
export function TodayHeader() {
  const { session } = useAuth()
  const unread = useUnreadCount()
  const name = (session?.email ?? '').split('@')[0]
  const unreadCount = unread.data ?? 0
  return (
    <header className="flex items-center gap-3">
      <Link to="/me" aria-label="Profile"
        className="flex size-11 items-center justify-center rounded-full bg-line text-[15px] font-semibold text-lime">
        {name.slice(0, 2).toUpperCase()}
      </Link>
      <div className="flex min-w-0 flex-1 flex-col">
        <span className="text-[13px] text-muted">{greeting()}</span>
        <h1 className="truncate text-[17px] font-semibold">{name}</h1>
      </div>
      <Link to="/notifications"
        aria-label={unreadCount === 0 ? 'Notifications' : `Notifications, ${unreadCount} unread`}
        className="relative flex size-11 items-center justify-center rounded-full bg-white/8 text-chalk">
        <BellIcon />
        {unreadCount > 0 && <span aria-hidden="true" className="absolute top-[9px] right-2.5 size-2 rounded-full bg-lime" />}
      </Link>
    </header>
  )
}
