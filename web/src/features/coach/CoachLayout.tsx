import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { useAuth } from '../../shared/auth/AuthContext'
import { LogoMark, UsersIcon } from '../../shared/ui/icons'

/**
 * The coach's frame (ui-design canvas: CoachClients), desktop-first: a sidebar with the logo, the navigation and the
 * coach's card, and the page beside it. On a narrow screen the sidebar wraps above the page. The navigation lists
 * only what Phase 1 has: Clients (plan templates, reports and notifications screens are not part of the demo).
 */
export function CoachLayout({ activeClients, children }: { activeClients: number; children: ReactNode }) {
  const { session, signOut } = useAuth()
  const name = (session?.email ?? '').split('@')[0]
  return (
    <div className="flex min-h-dvh flex-wrap">
      <aside className="flex max-w-full flex-[1_1_220px] flex-col gap-1.5 border-r border-[#222327] bg-[#141517] px-5 py-7">
        <div className="flex items-center gap-2.5 px-2 pb-6">
          <span className="text-lime"><LogoMark /></span>
          <b className="font-display text-xl tracking-[-0.02em]">FitSync</b>
          <span className="ml-auto inline-flex h-[22px] items-center rounded-full bg-lime/10 px-2 text-[11px] font-semibold text-olive-text">
            Coach
          </span>
        </div>
        <nav aria-label="Main">
          <Link to="/" aria-current="page"
            className="flex h-11 items-center gap-2.5 rounded-full bg-lime px-3.5 text-sm font-semibold text-ground">
            <UsersIcon size={18} />
            Clients
          </Link>
        </nav>
        <div className="mt-auto flex items-center gap-2.5 rounded-[22px] bg-surface p-3">
          <span className="flex size-9 shrink-0 items-center justify-center rounded-full bg-line text-[13px] font-semibold text-olive-text">
            {name.slice(0, 2).toUpperCase()}
          </span>
          <span className="flex min-w-0 flex-1 flex-col">
            <b className="truncate text-[13px]">{name}</b>
            <span className="text-xs text-muted">
              {activeClients} {activeClients === 1 ? 'client' : 'clients'}
            </span>
          </span>
          <button type="button" onClick={signOut} className="h-9 shrink-0 rounded-full border border-line px-3 text-xs">
            Sign out
          </button>
        </div>
      </aside>
      <main className="flex min-w-0 flex-[999_1_560px] flex-col gap-6 px-[clamp(16px,3vw,40px)] py-8">{children}</main>
    </div>
  )
}
