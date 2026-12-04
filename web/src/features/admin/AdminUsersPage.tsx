import { useState } from 'react'
import { useAuth } from '../../shared/auth/AuthContext'
import { localToday, shortDay } from '../../shared/dates'
import { AdminLayout } from './AdminLayout'
import { useAdminUsers, useChangeUser, type AdminRole, type AdminUser } from './api'

type Filter = 'ALL' | AdminRole | 'SUSPENDED'
const FILTERS: { id: Filter; label: string }[] = [
  { id: 'ALL', label: 'All' },
  { id: 'CLIENT', label: 'Clients' },
  { id: 'COACH', label: 'Coaches' },
  { id: 'ADMIN', label: 'Admins' },
  { id: 'SUSPENDED', label: 'Suspended' },
]
const ROLES: AdminRole[] = ['CLIENT', 'COACH', 'ADMIN']

/**
 * Users & roles (ui-design canvas: AdminUsers; FR-29): the totals, a filter, and every account with its role and
 * status. The administrator changes a role or suspends an account; a suspended account cannot sign in. Their own
 * row cannot be changed. "Last active" and "Invite user" of the design have no backend and are left out.
 */
export function AdminUsersPage() {
  const { session } = useAuth()
  const users = useAdminUsers()
  const change = useChangeUser()
  const [filter, setFilter] = useState<Filter>('ALL')
  const [words, setWords] = useState('')
  const all = users.data ?? []
  const shown = all.filter((user) => (filter === 'ALL' || (filter === 'SUSPENDED' ? user.status === 'SUSPENDED' : user.role === filter))
    && user.email.includes(words.trim().toLowerCase()))
  const count = (test: (user: AdminUser) => boolean) => all.filter(test).length

  return (
    <AdminLayout>
      <header className="flex flex-col gap-1">
        <span className="text-[13px] text-muted">Administration</span>
        <h1 className="font-display text-4xl font-bold tracking-[-0.02em]">Users &amp; roles</h1>
      </header>
      <section aria-label="Totals" className="grid grid-cols-[repeat(auto-fit,minmax(150px,1fr))] gap-3">
        <Tile label="Total users" value={all.length} />
        <Tile label="Clients" value={count((user) => user.role === 'CLIENT')} />
        <Tile label="Coaches" value={count((user) => user.role === 'COACH')} />
        <Tile label="Suspended" value={count((user) => user.status === 'SUSPENDED')} />
      </section>
      <section aria-label="Accounts" className="flex flex-col gap-3 rounded-[28px] bg-[#17181b] p-5">
        <div className="flex flex-wrap items-center gap-1.5">
          {FILTERS.map((option) => (
            <button key={option.id} type="button" aria-pressed={filter === option.id} onClick={() => setFilter(option.id)}
              className={`h-[34px] rounded-full px-3.5 text-[13px] ${filter === option.id ? 'bg-chalk font-semibold text-ground' : 'bg-[#1e1f23]'}`}>
              {option.label}
            </button>
          ))}
          <input type="search" value={words} onChange={(event) => setWords(event.target.value)} aria-label="Search by email"
            placeholder="Search by email"
            className="ml-auto h-[34px] w-56 max-w-full rounded-full border border-line bg-ground px-4 text-sm text-chalk outline-none focus:border-lime" />
        </div>
        {users.isError && <p role="alert" className="text-danger">{users.error.message}</p>}
        {change.error && <p role="alert" className="text-sm text-danger">{change.error.message}</p>}
        <div className="overflow-x-auto">
          <table className="w-full min-w-[620px] border-separate border-spacing-y-1.5 text-sm">
            <thead>
              <tr className="text-left text-xs text-muted">
                <th className="px-3 font-medium">User</th>
                <th className="font-medium">Role</th>
                <th className="font-medium">Status</th>
                <th className="font-medium">Joined</th>
                <th className="pr-3 text-right font-medium">Actions</th>
              </tr>
            </thead>
            <tbody>
              {shown.map((user) => {
                const self = user.id === session?.userId
                return (
                  <tr key={user.id} className="bg-[#1e1f23]">
                    <td className="rounded-l-[18px] p-3 font-semibold">{user.email}{self && <span className="ml-2 text-xs text-muted">you</span>}</td>
                    <td>
                      <select aria-label={`Role of ${user.email}`} value={user.role} disabled={self || change.isPending}
                        onChange={(event) => change.mutate({ id: user.id, role: event.target.value as AdminRole })}
                        className="h-8 rounded-full bg-line px-2.5 text-xs text-chalk disabled:opacity-60">
                        {ROLES.map((role) => <option key={role} value={role}>{role[0] + role.slice(1).toLowerCase()}</option>)}
                      </select>
                    </td>
                    <td>
                      <span className={`inline-flex h-6 items-center rounded-full px-2.5 text-[11px] font-semibold ${
                        user.status === 'ACTIVE' ? 'bg-lime/14 text-lime' : 'bg-danger/15 text-danger'}`}>
                        {user.status === 'ACTIVE' ? 'Active' : 'Suspended'}
                      </span>
                    </td>
                    <td className="text-muted">{shortDay(localToday(new Date(user.registeredAt)))}</td>
                    <td className="rounded-r-[18px] pr-3 text-right">
                      {!self && (
                        <button type="button" disabled={change.isPending}
                          onClick={() => change.mutate({ id: user.id, status: user.status === 'ACTIVE' ? 'SUSPENDED' : 'ACTIVE' })}
                          className={`h-8 rounded-full px-3 text-xs disabled:opacity-60 ${user.status === 'ACTIVE' ? 'border border-danger/40 text-danger' : 'bg-line'}`}>
                          {user.status === 'ACTIVE' ? 'Suspend' : 'Reactivate'}
                        </button>
                      )}
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>
        {users.data && shown.length === 0 && <p className="text-sm text-muted">No account matches.</p>}
      </section>
    </AdminLayout>
  )
}

function Tile({ label, value }: { label: string; value: number }) {
  return (
    <div className="flex flex-col gap-1 rounded-[24px] bg-surface p-4">
      <span className="text-xs text-muted">{label}</span>
      <b className="font-display text-3xl">{value}</b>
    </div>
  )
}
