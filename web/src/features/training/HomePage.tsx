import { useNavigate } from 'react-router'
import { useAuth } from '../../shared/auth/AuthContext'
import { useStartWorkout } from './api'

/** The first screen after signing in. A client starts a workout here (FR-05); week 8 adds the coach's screens. */
export function HomePage() {
  const { session, signOut } = useAuth()
  const navigate = useNavigate()
  const start = useStartWorkout()
  if (!session) {
    return null
  }
  const isCoach = session.role === 'COACH'
  return (
    <main className="mx-auto flex min-h-dvh max-w-md flex-col gap-6 px-6 py-10">
      <header className="flex items-center justify-between">
        <div>
          <p className="text-xs font-semibold tracking-[0.08em] text-muted uppercase">{isCoach ? 'Coach' : 'Today'}</p>
          <h1 className="font-display text-3xl font-bold tracking-tight">Hi, {session.email}</h1>
        </div>
        <button className="h-11 rounded-full border border-line px-5 text-sm" type="button" onClick={signOut}>
          Sign out
        </button>
      </header>
      {isCoach ? (
        <section className="rounded-3xl bg-surface p-6 text-muted">Your clients will appear here.</section>
      ) : (
        <section className="flex flex-col gap-4 rounded-3xl bg-surface p-6">
          <p className="text-muted">Ready to train? Your suggested weights are filled in for you.</p>
          {start.error && (
            <p role="alert" className="text-sm text-danger">
              {start.error.message}
            </p>
          )}
          <button
            type="button"
            className="h-14 rounded-full bg-lime font-semibold text-ground disabled:opacity-60"
            disabled={start.isPending}
            onClick={() =>
              start.mutate(undefined, { onSuccess: (workout) => navigate(`/workouts/${workout.id}`) })
            }
          >
            Start workout
          </button>
        </section>
      )}
    </main>
  )
}
