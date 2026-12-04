import type { ReactNode } from 'react'
import { Link, useLocation } from 'react-router'
import { DumbbellIcon, ForkIcon, HomeIcon, UserIcon, UsersIcon } from '../shared/ui/icons'

interface NavItem {
  to: string
  label: string
  icon: ReactNode
  /** The paths that belong to this item, e.g. Body metrics belongs to Today. */
  owns: (pathname: string) => boolean
}

/**
 * The five destinations of the design: Today, Train, Eat, Social and Me.
 */
const ITEMS: NavItem[] = [
  { to: '/', label: 'Today', icon: <HomeIcon />,
    owns: (path) => path === '/' || path.startsWith('/body') || path.startsWith('/notifications') },
  { to: '/train', label: 'Train', icon: <DumbbellIcon size={22} />,
    owns: (path) => path.startsWith('/train') || path.startsWith('/exercises') || path.startsWith('/workouts') },
  { to: '/nutrition', label: 'Eat', icon: <ForkIcon size={22} />, owns: (path) => path.startsWith('/nutrition') },
  { to: '/social', label: 'Social', icon: <UsersIcon size={22} />,
    owns: (path) => path.startsWith('/social') || path.startsWith('/challenges') },
  { to: '/me', label: 'Me', icon: <UserIcon size={22} />, owns: (path) => path.startsWith('/me') },
]

/**
 * The floating pill navigation of the design (ui-design canvas: Dashboard, Social): the active destination is a lime
 * pill with its name, the others are icons with an accessible name.
 */
export function BottomNav() {
  const { pathname } = useLocation()
  return (
    <nav
      aria-label="Main"
      className="fixed inset-x-4 bottom-4 mx-auto flex h-[68px] max-w-[358px] items-center justify-between rounded-full border border-line bg-[#1e1f23] px-2.5"
    >
      {ITEMS.map((item) => {
        const active = item.owns(pathname)
        return active ? (
          <Link key={item.to} to={item.to} aria-current="page"
            className="flex h-12 items-center gap-2 rounded-full bg-lime px-4 text-[13px] font-semibold text-ground">
            {item.icon}
            {item.label}
          </Link>
        ) : (
          <Link key={item.to} to={item.to} aria-label={item.label}
            className="flex size-12 items-center justify-center rounded-full text-muted">
            {item.icon}
          </Link>
        )
      })}
    </nav>
  )
}
