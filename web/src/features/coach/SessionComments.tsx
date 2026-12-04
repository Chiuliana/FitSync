import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { useAuth } from '../../shared/auth/AuthContext'
import { localToday, shortDay } from '../../shared/dates'

/** A coach's comment on a session (FR-18). */
export interface SessionComment {
  id: string
  workoutId: string
  text: string
  createdAt: string
  coachId: string
  coachEmail: string | null
}

function useCoachComments(clientId: string) {
  const { api } = useAuth()
  return useQuery({
    queryKey: ['session-comments', clientId],
    queryFn: () => api<SessionComment[]>(`/api/v1/coach/clients/${clientId}/comments`),
  })
}

function useComment(clientId: string) {
  const { api } = useAuth()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ workoutId, text }: { workoutId: string; text: string }) =>
      api<SessionComment>(`/api/v1/coach/clients/${clientId}/workouts/${workoutId}/comments`,
        { method: 'POST', body: { text } }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['session-comments', clientId] }),
  })
}

/**
 * Sessions with comments (ui-design canvas: CoachClientReport; FR-18): the client's latest workouts, what the coach
 * already wrote on each, and a box to write a new comment. The client sees it under that workout.
 */
export function SessionComments({ clientId, name, sessions }: { clientId: string; name: string;
  sessions: { id: string; completedAt: string }[] }) {
  const comments = useCoachComments(clientId)
  const comment = useComment(clientId)
  const [open, setOpen] = useState<string | null>(null)
  const [text, setText] = useState('')
  const shown = sessions.slice(0, 5)

  return (
    <section aria-labelledby="sessions-title" className="flex flex-col gap-3 rounded-[28px] bg-[#17181b] p-5">
      <h2 id="sessions-title" className="text-lg font-semibold">Sessions</h2>
      {shown.length === 0 && <p className="text-sm text-muted">No completed workout yet.</p>}
      <ul className="flex flex-col gap-2">
        {shown.map((session) => {
          const own = (comments.data ?? []).filter((item) => item.workoutId === session.id)
          return (
            <li key={session.id} aria-label={`Session ${shortDay(localToday(new Date(session.completedAt)))}`}
              className="flex flex-col gap-2 rounded-2xl bg-[#1e1f23] px-3.5 py-3 text-[13px]">
              <div className="flex items-center gap-2">
                <b className="flex-1 font-medium">Workout · {shortDay(localToday(new Date(session.completedAt)))}</b>
                <button type="button" onClick={() => { setOpen(open === session.id ? null : session.id); setText('') }}
                  className="h-8 rounded-full bg-line px-3 text-xs">{open === session.id ? 'Close' : 'Comment'}</button>
              </div>
              {own.map((item) => (
                <p key={item.id} className="rounded-xl bg-ground px-3 py-2 leading-snug">
                  {item.text} <span className="text-muted">— you</span>
                </p>
              ))}
              {open === session.id && (
                <form className="flex flex-col gap-2" onSubmit={(event) => {
                  event.preventDefault()
                  comment.mutate({ workoutId: session.id, text }, { onSuccess: () => { setOpen(null); setText('') } })
                }}>
                  <label className="flex flex-col gap-1 text-xs text-muted">
                    Comment for {name}
                    <textarea value={text} maxLength={500} rows={2} onChange={(event) => setText(event.target.value)}
                      className="rounded-xl bg-ground p-2.5 text-sm text-chalk outline-none" />
                  </label>
                  <button type="submit" disabled={comment.isPending || text.trim() === ''}
                    className="h-9 self-end rounded-full bg-lime px-4 text-[13px] font-semibold text-ground disabled:opacity-60">
                    Send
                  </button>
                </form>
              )}
            </li>
          )
        })}
      </ul>
      {comment.error && <p role="alert" className="text-sm text-danger">{comment.error.message}</p>}
    </section>
  )
}
