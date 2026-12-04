import { useState, type FormEvent } from 'react'
import { useAnswerFriendRequest, useSendFriendRequest } from './api'
import type { Friendship } from './types'

/**
 * Adding friends (FR-19), opened from the Social header: a request by email, the requests received with Accept and
 * Reject, and the requests sent that wait for an answer. The design's add-friend button leads here.
 */
export function AddFriendPanel({ requests }: { requests: Friendship[] }) {
  const [email, setEmail] = useState('')
  const send = useSendFriendRequest()
  const answer = useAnswerFriendRequest()
  const received = requests.filter((request) => request.direction === 'RECEIVED')
  const sent = requests.filter((request) => request.direction === 'SENT')
  const submit = (event: FormEvent) => {
    event.preventDefault()
    send.mutate(email.trim(), { onSuccess: () => setEmail('') })
  }
  return (
    <section aria-label="Add friends" className="flex flex-col gap-3 rounded-[28px] bg-surface p-4">
      <form onSubmit={submit} className="flex flex-col gap-2">
        <label htmlFor="friend-email" className="text-[13px] text-muted">Friend’s email</label>
        <div className="flex gap-2">
          <input id="friend-email" type="email" required value={email} onChange={(event) => setEmail(event.target.value)}
            placeholder="friend@example.com"
            className="h-11 min-w-0 flex-1 rounded-full border border-line bg-ground px-4 text-sm outline-none placeholder:text-[#8a8a83] focus:border-lime" />
          <button type="submit" disabled={send.isPending || email.trim() === ''}
            className="h-11 rounded-full bg-lime px-4 text-[13px] font-semibold text-ground disabled:opacity-60">
            Send
          </button>
        </div>
        {send.error && <p role="alert" className="text-sm text-danger">{send.error.message}</p>}
        {send.isSuccess && <p className="text-sm text-lime">Request sent.</p>}
      </form>
      {received.length > 0 && (
        <div className="flex flex-col gap-2">
          <span className="text-xs tracking-[0.08em] text-muted uppercase">Requests for you</span>
          {answer.error && <p role="alert" className="text-sm text-danger">{answer.error.message}</p>}
          <ul className="flex flex-col gap-2">
            {received.map((request) => (
              <li key={request.id} className="flex items-center gap-2 rounded-full bg-ground py-1.5 pr-1.5 pl-4">
                <span className="min-w-0 flex-1 truncate text-sm">{request.friendEmail}</span>
                <button type="button" disabled={answer.isPending}
                  onClick={() => answer.mutate({ id: request.id, answer: 'ACCEPT' })}
                  className="h-11 rounded-full bg-lime px-4 text-[13px] font-semibold text-ground disabled:opacity-60">
                  Accept
                </button>
                <button type="button" disabled={answer.isPending}
                  onClick={() => answer.mutate({ id: request.id, answer: 'REJECT' })}
                  className="h-11 rounded-full border border-[#3a3b40] px-4 text-[13px] disabled:opacity-60">
                  Reject
                </button>
              </li>
            ))}
          </ul>
        </div>
      )}
      {sent.length > 0 && (
        <div className="flex flex-col gap-1">
          <span className="text-xs tracking-[0.08em] text-muted uppercase">Waiting for an answer</span>
          {sent.map((request) => (
            <span key={request.id} className="truncate text-sm text-muted">{request.friendEmail}</span>
          ))}
        </div>
      )}
    </section>
  )
}
