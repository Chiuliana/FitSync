import { useState } from 'react'
import { useAuth } from '../../shared/auth/AuthContext'
import { greeting, localToday, longDay } from '../../shared/dates'
import { SearchIcon } from '../../shared/ui/icons'
import { useClientProgress, useCoachLinks, useSuggestionQueue } from './api'
import { ClientsCard } from './ClientsCard'
import { CoachLayout } from './CoachLayout'
import { SuggestionQueue } from './SuggestionQueue'
import type { ClientProgress } from './types'

/**
 * The coach's first screen (ui-design canvas: CoachClients; FR-17, FR-18): four numbers on top, the progression
 * suggestions to review, and the clients with their latest progress. The search filters the clients by email.
 * Everything comes from the Coaching endpoints; declined invitations and ended links are not shown.
 */
export function CoachHomePage() {
  const { session } = useAuth()
  const today = localToday()
  const [search, setSearch] = useState('')
  const links = useCoachLinks()
  const queue = useSuggestionQueue()
  const shown = (links.data ?? []).filter((link) => link.status === 'ACTIVE' || link.status === 'PENDING')
  const active = shown.filter((link) => link.status === 'ACTIVE')
  const pendingInvitations = shown.length - active.length
  const progressQueries = useClientProgress(active.map((link) => link.clientId))
  const progress = new Map<string, ClientProgress>()
  progressQueries.forEach((query) => query.data && progress.set(query.data.clientId, query.data))
  const workoutsLast7Days = [...progress.values()].reduce((sum, client) => sum + client.workoutsLast7Days, 0)
  const thisMonth = today.slice(0, 7)
  const joinedThisMonth = active.filter((link) => link.respondedAt && localToday(new Date(link.respondedAt))
    .startsWith(thisMonth)).length
  const toReview = (queue.data ?? []).filter((suggestion) => suggestion.status === 'PROPOSED').length
  const needle = search.trim().toLowerCase()
  const found = needle ? shown.filter((link) => link.clientEmail.toLowerCase().includes(needle)) : shown

  return (
    <CoachLayout>
      <header className="flex flex-wrap items-end justify-between gap-4">
        <div className="flex flex-col gap-1">
          <span className="text-[13px] text-muted">{longDay(today)}</span>
          <h1 className="font-display text-4xl font-bold tracking-[-0.02em]">
            {greeting()}, {(session?.email ?? '').split('@')[0]}
          </h1>
        </div>
        <label className="flex h-12 w-80 max-w-full items-center gap-2.5 rounded-full border border-line bg-surface px-[18px]">
          <span className="text-muted"><SearchIcon size={16} /></span>
          <input
            type="search"
            aria-label="Search clients"
            placeholder="Search clients"
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            className="min-w-0 flex-1 bg-transparent text-sm outline-none placeholder:text-[#8a8a83]"
          />
        </label>
      </header>

      <section aria-label="Summary" className="grid grid-cols-[repeat(auto-fit,minmax(200px,1fr))] gap-3.5">
        <Stat label="Pending suggestions" value={toReview} note="Need your review" highlight />
        <Stat label="Active clients" value={active.length}
          note={joinedThisMonth > 0 ? `+${joinedThisMonth} this month` : 'Accepted invitations'} noteAccent={joinedThisMonth > 0} />
        <Stat label="Workouts" value={workoutsLast7Days} note="Last 7 days, all clients" />
        <Stat label="Invitations" value={pendingInvitations} note="Waiting for an answer" />
      </section>

      {(links.isError || queue.isError) && (
        <p role="alert" className="text-danger">{(links.error ?? queue.error)?.message}</p>
      )}
      <div className="flex flex-wrap items-start gap-5">
        {queue.data && <SuggestionQueue queue={queue.data} />}
        {links.data && <ClientsCard links={found} progress={progress} today={today} />}
      </div>
    </CoachLayout>
  )
}

interface StatProps {
  label: string
  value: number
  note: string
  /** The lime card: what needs the coach now. */
  highlight?: boolean
  noteAccent?: boolean
}

function Stat({ label, value, note, highlight, noteAccent }: StatProps) {
  return (
    <div className={`flex flex-col gap-1.5 rounded-[28px] p-5 ${highlight ? 'bg-lime text-ground' : 'bg-surface'}`}>
      <span className={`text-[13px] ${highlight ? 'font-semibold' : 'text-muted'}`}>{label}</span>
      <b className="font-display text-[40px] leading-none tabular-nums">{value}</b>
      <span className={`text-xs ${highlight ? '' : noteAccent ? 'text-lime' : 'text-muted'}`}>{note}</span>
    </div>
  )
}
