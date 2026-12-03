import { useAuth } from '../../shared/auth/AuthContext'

/**
 * The first screen after signing in. A placeholder for now: step 8 of week 5 adds the active workout here for clients;
 * week 8 adds the coach's screens.
 */
export function HomePage() {
  const { session, signOut } = useAuth()
  if (!session) {
    return null
  }
  return (
    <main className="mx-auto flex min-h-dvh max-w-md flex-col gap-6 px-6 py-10">
      <header className="flex items-center justify-between">
        <div>
          <p className="text-xs font-semibold tracking-[0.08em] text-muted uppercase">
            {session.role === 'COACH' ? 'Coach' : 'Today'}
          </p>
          <h1 className="font-display text-3xl font-bold tracking-tight">Hi, {session.email}</h1>
        </div>
        <button className="h-11 rounded-full border border-line px-5 text-sm" type="button" onClick={signOut}>
          Sign out
        </button>
      </header>
      <section className="rounded-3xl bg-surface p-6 text-muted">
        {session.role === 'COACH' ? 'Your clients will appear here.' : 'Your workout will appear here.'}
      </section>
    </main>
  )
}
