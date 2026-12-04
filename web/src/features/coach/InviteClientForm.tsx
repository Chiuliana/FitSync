import { useState, type FormEvent } from 'react'
import { useInviteClient } from './api'

/**
 * Invites a client by email (decision of week 5: the coach invites, the client accepts on Today). The backend
 * refuses an unknown email, a client who already has a coach, or an invitation that already exists, and says why.
 */
export function InviteClientForm({ onDone }: { onDone: () => void }) {
  const [email, setEmail] = useState('')
  const invite = useInviteClient()
  const submit = (event: FormEvent) => {
    event.preventDefault()
    invite.mutate(email.trim(), { onSuccess: onDone })
  }
  return (
    <form onSubmit={submit} className="flex flex-col gap-2 rounded-[18px] border border-lime/35 bg-ground p-3">
      <div className="flex flex-wrap items-center gap-2.5">
        <label htmlFor="invite-email" className="text-xs text-muted">Client’s email</label>
        <input
          id="invite-email"
          type="email"
          required
          autoFocus
          value={email}
          onChange={(event) => setEmail(event.target.value)}
          placeholder="client@example.com"
          className="h-10 min-w-0 flex-1 rounded-full border border-line bg-surface px-4 text-sm outline-none placeholder:text-[#8a8a83] focus:border-lime"
        />
        <button type="submit" disabled={invite.isPending || email.trim() === ''}
          className="h-10 rounded-full bg-lime px-4 text-[13px] font-semibold text-ground disabled:opacity-60">
          Send invitation
        </button>
      </div>
      {invite.error && <p role="alert" className="text-sm text-danger">{invite.error.message}</p>}
    </form>
  )
}
