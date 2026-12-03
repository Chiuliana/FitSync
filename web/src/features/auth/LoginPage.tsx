import { useState, type FormEvent } from 'react'
import { useMutation } from '@tanstack/react-query'
import { Navigate, useLocation, useNavigate } from 'react-router'
import { useAuth } from '../../shared/auth/AuthContext'

/** Sign in (FR-01, FR-02): email and password; the token is kept, so the user stays signed in. */
export function LoginPage() {
  const { session, signIn } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const from = (location.state as { from?: string } | null)?.from ?? '/'
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const login = useMutation({
    mutationFn: () => signIn(email, password),
    onSuccess: () => navigate(from, { replace: true }),
  })

  if (session && !login.isPending) {
    return <Navigate to={from} replace />
  }

  function submit(event: FormEvent) {
    event.preventDefault()
    login.mutate()
  }

  return (
    <main className="mx-auto flex min-h-dvh max-w-md flex-col justify-center gap-8 px-6">
      <header>
        <p className="text-xs font-semibold tracking-[0.08em] text-lime uppercase">FitSync</p>
        <h1 className="font-display mt-2 text-4xl font-bold tracking-tight">Sign in</h1>
      </header>
      <form className="flex flex-col gap-4" onSubmit={submit} noValidate>
        <label className="flex flex-col gap-2 text-sm text-muted">
          Email
          <input
            className="h-14 rounded-full border border-line bg-surface px-6 text-base text-chalk outline-none focus:border-lime"
            type="email"
            autoComplete="email"
            required
            value={email}
            onChange={(e) => setEmail(e.target.value)}
          />
        </label>
        <label className="flex flex-col gap-2 text-sm text-muted">
          Password
          <input
            className="h-14 rounded-full border border-line bg-surface px-6 text-base text-chalk outline-none focus:border-lime"
            type="password"
            autoComplete="current-password"
            required
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
        </label>
        {login.error && (
          <p role="alert" className="text-sm text-danger">
            {login.error.message}
          </p>
        )}
        <button
          className="mt-2 h-14 rounded-full bg-lime text-base font-semibold text-ground disabled:opacity-60"
          type="submit"
          disabled={login.isPending || !email || !password}
        >
          {login.isPending ? 'Signing in…' : 'Sign in'}
        </button>
      </form>
    </main>
  )
}
