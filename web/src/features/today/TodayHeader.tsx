import { useState } from 'react'
import { useAuth } from '../../shared/auth/AuthContext'
import { greeting } from '../../shared/dates'
import { BellIcon } from '../../shared/ui/icons'
import { useUnreadCount } from './api'

/**
 * The top of Today (ui-design canvas: Dashboard): avatar, greeting and name, and the notifications bell. The backend
 * keeps no display name, so the name is the part of the email before "@". The avatar opens a small menu with sign
 * out. The bell shows a dot for unread notifications (FR-24); their screen is not part of the Phase 1 demo.
 */
export function TodayHeader() {
  const { session, signOut } = useAuth()
  const unread = useUnreadCount()
  const [menuOpen, setMenuOpen] = useState(false)
  const email = session?.email ?? ''
  const name = email.split('@')[0]
  const unreadCount = unread.data ?? 0
  return (
    <header className="relative flex items-center gap-3">
      <button
        type="button"
        aria-label="Account"
        aria-expanded={menuOpen}
        aria-controls="account-menu"
        onClick={() => setMenuOpen((open) => !open)}
        className="flex size-11 items-center justify-center rounded-full bg-line text-[15px] font-semibold text-lime"
      >
        {name.slice(0, 2).toUpperCase()}
      </button>
      <div className="flex min-w-0 flex-1 flex-col">
        <span className="text-[13px] text-muted">{greeting()}</span>
        <h1 className="truncate text-[17px] font-semibold">{name}</h1>
      </div>
      <span
        role="img"
        aria-label={unreadCount === 0 ? 'No unread notifications' : `${unreadCount} unread notifications`}
        className="relative flex size-11 items-center justify-center rounded-full bg-white/8 text-chalk"
      >
        <BellIcon />
        {unreadCount > 0 && <span className="absolute top-[9px] right-2.5 size-2 rounded-full bg-pulse" />}
      </span>
      {menuOpen && (
        <div
          id="account-menu"
          className="absolute top-14 left-0 z-10 flex w-64 flex-col gap-3 rounded-3xl border border-line bg-surface p-4"
        >
          <span className="truncate text-sm text-muted">{email}</span>
          <button type="button" onClick={signOut} className="h-11 rounded-full border border-line text-sm">
            Sign out
          </button>
        </div>
      )}
    </header>
  )
}
