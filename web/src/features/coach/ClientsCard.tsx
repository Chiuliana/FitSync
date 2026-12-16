import { useState } from 'react'
import { Link } from 'react-router'
import { daysAgo } from '../../shared/dates'
import { EndCoachingButton } from './EndCoachingButton'
import { InviteClientForm } from './InviteClientForm'
import type { ClientProgress, CoachLink } from './types'

interface ClientsCardProps {
  /** The active clients and the pending invitations, already filtered by the search. */
  links: CoachLink[]
  /** Each active client's progress, by client id; missing while it loads. */
  progress: Map<string, ClientProgress>
  today: string
}

/**
 * "Clients" (ui-design canvas: CoachClients; FR-17): a row per client with the last workout, the workouts of the last
 * seven days, the 7-day average weight and a button that ends the coaching, and the invitations still waiting for an answer. The button opens the
 * invite form. The design's plan and adherence columns are left out: the backend does not give them to a coach.
 */
export function ClientsCard({ links, progress, today }: ClientsCardProps) {
  const [inviting, setInviting] = useState(false)
  return (
    <section aria-labelledby="clients-title" className="flex min-w-0 flex-[1_1_420px] flex-col gap-3 rounded-[28px] bg-surface-2 p-5">
      <div className="flex items-center justify-between">
        <h2 id="clients-title" className="text-lg font-semibold">Clients</h2>
        <button type="button" aria-expanded={inviting} onClick={() => setInviting((open) => !open)}
          className="h-9 rounded-full bg-chalk px-3.5 text-[13px] font-semibold text-ground">
          Invite client
        </button>
      </div>
      {inviting && <InviteClientForm onDone={() => setInviting(false)} />}
      {links.length === 0 ? (
        <p className="text-sm text-muted">No clients yet. Invite one by email.</p>
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full min-w-[460px] border-separate border-spacing-y-1.5 text-sm">
            <thead>
              <tr className="text-left text-xs text-muted">
                <th className="px-3 font-medium">Client</th>
                <th className="font-medium">Last workout</th>
                <th className="font-medium">Last 7 days</th>
                <th className="font-medium">Weight · 7-day avg</th>
                <th className="pr-3"><span className="sr-only">End coaching</span></th>
              </tr>
            </thead>
            <tbody>
              {links.map((link) => {
                const client = progress.get(link.clientId)
                const last = client?.recentWorkouts[0]
                return (
                  <tr key={link.id} className="bg-[#1e1f23]">
                    <td className="rounded-l-[18px] p-3">
                      {link.status === 'ACTIVE' ? (
                        <Link to={`/coach/reports?clientId=${link.clientId}`} className="block font-bold text-chalk">
                          {link.clientEmail.split('@')[0]} <span aria-hidden="true" className="text-muted">›</span>
                        </Link>
                      ) : (
                        <b className="block">{link.clientEmail.split('@')[0]}</b>
                      )}
                      <span className="text-xs text-muted">{link.clientEmail}</span>
                    </td>
                    {link.status === 'PENDING' ? (
                      <td colSpan={4} className="rounded-r-[18px] pr-3">
                        <span className="inline-flex h-[26px] items-center rounded-full bg-line px-2.5 text-xs font-semibold">
                          Invited · waiting for an answer
                        </span>
                      </td>
                    ) : (
                      <>
                        <td>{client ? (last ? daysAgo(last.completedAt, today) : 'None yet') : '…'}</td>
                        <td>
                          {client && (
                            <span className="font-semibold text-lime">
                              {client.workoutsLast7Days} {client.workoutsLast7Days === 1 ? 'workout' : 'workouts'}
                            </span>
                          )}
                        </td>
                        <td>{client?.bodyWeight ? `${client.bodyWeight.average7dKg} kg` : client ? '–' : ''}</td>
                        <td className="rounded-r-[18px] pr-3 text-right">
                          <EndCoachingButton linkId={link.id} name={link.clientEmail.split('@')[0]}
                            consequence="You no longer see their progress, review their suggestions or assign plans. They keep their current plan." />
                        </td>
                      </>
                    )}
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>
      )}
    </section>
  )
}
