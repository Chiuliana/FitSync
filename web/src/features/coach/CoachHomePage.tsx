import { useAuth } from '../../shared/auth/AuthContext'

/** The coach's first screen. Their clients and the suggestions to review come in branch 2 (FR-17, FR-18). */
export function CoachHomePage() {
  const { session, signOut } = useAuth()
  return (
    <main className="mx-auto flex min-h-dvh max-w-5xl flex-col gap-6 px-6 py-10">
      <header className="flex items-center justify-between">
        <div>
          <p className="text-xs font-semibold tracking-[0.08em] text-muted uppercase">Coach</p>
          <h1 className="font-display text-3xl font-bold tracking-tight">Hi, {session?.email}</h1>
        </div>
        <button className="h-11 rounded-full border border-line px-5 text-sm" type="button" onClick={signOut}>
          Sign out
        </button>
      </header>
      <section className="rounded-3xl bg-surface p-6 text-muted">Your clients will appear here.</section>
    </main>
  )
}
