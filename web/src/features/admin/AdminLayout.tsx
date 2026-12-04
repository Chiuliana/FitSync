import type { ReactNode } from 'react'
import { NavLink } from 'react-router'
import { useAuth } from '../../shared/auth/AuthContext'
import { DownloadIcon, ListIcon, LogoMark, ShieldIcon, UsersIcon } from '../../shared/ui/icons'

/**
 * The administrator's desktop frame (ui-design canvas: AdminUsers, AdminCatalog): the sidebar with the Admin badge,
 * Users & roles and Catalog (FR-29), and the two screens that stay future work: moderation (photos are Media) and GDPR
 * requests (clients export and delete their own data from their profile).
 */
export function AdminLayout({ children }: { children: ReactNode }) {
  const { session, signOut } = useAuth()
  const name = (session?.email ?? '').split('@')[0]
  const link = ({ isActive }: { isActive: boolean }) => `flex h-11 items-center gap-2.5 rounded-full px-3.5 text-sm ${
    isActive ? 'bg-lime font-semibold text-ground' : 'text-chalk hover:bg-surface'}`
  return (
    <div className="flex min-h-dvh flex-wrap">
      <aside className="flex max-w-full flex-[1_1_220px] flex-col gap-1.5 border-r border-[#222327] bg-[#141517] px-5 py-7">
        <div className="flex items-center gap-2.5 px-2 pb-6">
          <span className="text-lime"><LogoMark /></span>
          <b className="font-display text-xl tracking-[-0.02em]">FitSync</b>
          <span className="ml-auto inline-flex h-[22px] items-center rounded-full bg-chalk px-2 text-[11px] font-semibold text-ground">Admin</span>
        </div>
        <nav aria-label="Main" className="flex flex-col gap-1.5">
          <NavLink to="/admin/users" className={link}><UsersIcon size={18} />Users &amp; roles</NavLink>
          <NavLink to="/" end className={link}><ListIcon size={18} />Catalog</NavLink>
          <Later icon={<ShieldIcon size={18} />}>Moderation</Later>
          <Later icon={<DownloadIcon size={18} />}>GDPR requests</Later>
        </nav>
        <div className="mt-auto flex flex-wrap items-center gap-2.5 rounded-[22px] bg-surface p-3">
          <span className="flex size-9 shrink-0 items-center justify-center rounded-full bg-line text-[13px] font-semibold">
            {name.slice(0, 2).toUpperCase()}
          </span>
          <span className="flex min-w-[96px] flex-1 flex-col">
            <b className="truncate text-[13px]">{name}</b>
            <span className="text-xs whitespace-nowrap text-muted">Administrator</span>
          </span>
          <button type="button" onClick={signOut} className="ml-auto h-9 shrink-0 rounded-full border border-line px-3 text-xs">Sign out</button>
        </div>
      </aside>
      <main className="flex min-w-0 flex-[999_1_560px] flex-col gap-6 px-[clamp(16px,3vw,40px)] py-8">{children}</main>
    </div>
  )
}

function Later({ icon, children }: { icon: ReactNode; children: ReactNode }) {
  return (
    <span aria-disabled="true" className="flex h-11 items-center gap-2.5 rounded-full px-3.5 text-sm text-muted">
      {icon}{children}<span className="ml-auto text-[11px]">later</span>
    </span>
  )
}
