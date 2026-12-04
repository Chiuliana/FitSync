import { Link, useLocation } from 'react-router'
import { HomeIcon } from '../shared/ui/icons'

/**
 * The floating pill navigation of the design (ui-design canvas: Dashboard). It lists only the destinations the
 * Phase 1 app has: Today (with Body metrics under it) now, Social with the challenges branch. The active one is a
 * lime pill with its name; the others are icons.
 */
export function BottomNav() {
  const { pathname } = useLocation()
  const todayActive = pathname === '/' || pathname.startsWith('/body')
  return (
    <nav
      aria-label="Main"
      className="fixed inset-x-4 bottom-4 mx-auto flex h-[68px] max-w-[358px] items-center justify-between rounded-full border border-line bg-[#1e1f23] px-2.5"
    >
      <Link
        to="/"
        aria-current={todayActive ? 'page' : undefined}
        className={`flex h-12 items-center gap-2 rounded-full px-4 text-[13px] font-semibold ${
          todayActive ? 'bg-lime text-ground' : 'text-muted'
        }`}
      >
        <HomeIcon />
        Today
      </Link>
    </nav>
  )
}
