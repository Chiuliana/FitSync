import { useState, type FormEvent } from 'react'
import { useMutation } from '@tanstack/react-query'
import { Link, Navigate, useLocation, useNavigate } from 'react-router'
import { useAuth } from '../../shared/auth/AuthContext'
import { ArrowRightIcon, LogoMark, MailIcon } from '../../shared/ui/icons'
import { PasswordField } from './PasswordField'

/**
 * Sign in (ui-design canvas: Login; FR-01, FR-02): a green hero with two cards that show what FitSync does, and the
 * form in a sheet at the bottom. The token is always kept, so there is no "keep me signed in" box; the backend has
 * no password reset, so there is no "forgot password" link.
 */
export function LoginPage() {
  const { session, restoring, signIn } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const from = (location.state as { from?: string } | null)?.from ?? '/'
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const login = useMutation({
    mutationFn: () => signIn(email, password),
    onSuccess: () => navigate(from, { replace: true }),
  })

  if (restoring) {
    return null                                        // a kept session is being renewed
  }
  if (session && !login.isPending) {
    return <Navigate to={from} replace />
  }

  function submit(event: FormEvent) {
    event.preventDefault()
    login.mutate()
  }

  return (
    <main className="relative mx-auto flex min-h-dvh max-w-[390px] flex-col overflow-hidden">
      <div aria-hidden="true"
        className="absolute -inset-x-20 -top-[120px] h-[520px] bg-[radial-gradient(55%_55%_at_50%_45%,#3e6a12_0%,#1a2a0b_55%,#0f1012_100%)]" />
      <div aria-hidden="true"
        className="font-display absolute inset-x-0 top-24 text-center text-[150px] leading-[0.82] font-extrabold tracking-[-0.06em] text-white/6">
        FIT<br />SYNC
      </div>

      <div className="relative flex items-center gap-2.5 px-6 pt-7 text-lime">
        <LogoMark />
        <b className="font-display text-lg tracking-[-0.02em] text-chalk">FitSync</b>
      </div>

      <div aria-hidden="true" className="relative h-[290px]">
        <div className="absolute top-[46px] left-6 flex w-[196px] -rotate-[4deg] flex-col gap-2 rounded-3xl border border-[#2e3a1e] bg-[#1b1c1f]/92 p-3.5">
          <span className="text-[11px] text-muted">Next session · Bench Press</span>
          <span className="flex items-baseline gap-1.5">
            <b className="font-display text-[30px]">82.5</b><span className="text-[13px] text-muted">kg × 8</span>
          </span>
          <span className="inline-flex h-6 items-center self-start rounded-full bg-lime px-2.5 text-[11px] font-bold text-ground">
            ↑ +2.5 kg suggested
          </span>
        </div>
        <div className="absolute top-[150px] right-[22px] flex w-[150px] rotate-[5deg] flex-col gap-1 rounded-[22px] bg-chalk px-3.5 py-3 text-ground">
          <span className="text-[11px] font-semibold">This week</span>
          <b className="font-display text-2xl leading-none">3 / 4</b>
          <span className="flex h-4 gap-[3px]">
            {[1, 1, 1, 0].map((done, index) => (
              <span key={index} className={`flex-1 rounded-sm ${done ? 'bg-ground' : 'bg-ground/25'}`} />
            ))}
          </span>
        </div>
      </div>

      <form onSubmit={submit} noValidate
        className="relative mt-auto flex flex-col gap-3.5 rounded-t-[36px] border-t border-[#26281f] bg-surface-2 px-5 pt-6 pb-7">
        <div className="flex flex-col gap-1">
          <h1 className="font-display text-[28px] font-bold tracking-[-0.02em]">Welcome back</h1>
          <span className="text-sm text-muted">Sign in to continue your plan.</span>
        </div>
        <label className="flex h-14 items-center gap-3 rounded-full border border-line bg-ground px-[18px] focus-within:border-lime">
          <span className="text-muted"><MailIcon size={18} /></span>
          <span className="sr-only">Email</span>
          <input type="email" autoComplete="email" required value={email} placeholder="Email"
            onChange={(event) => setEmail(event.target.value)}
            className="min-w-0 flex-1 bg-transparent text-base text-chalk outline-none placeholder:text-[#8a8a83]" />
        </label>
        <PasswordField value={password} onChange={setPassword} autoComplete="current-password" />
        {login.error && <p role="alert" className="text-sm text-danger">{login.error.message}</p>}
        <button type="submit" disabled={login.isPending || !email || !password}
          className="flex h-[58px] items-center justify-between rounded-full bg-lime pr-2 pl-6 text-base font-bold text-ground disabled:opacity-60">
          {login.isPending ? 'Signing in…' : 'Sign in'}
          <span aria-hidden="true" className="flex size-11 items-center justify-center rounded-full bg-ground text-lime">
            <ArrowRightIcon size={18} />
          </span>
        </button>
        <p className="text-center text-sm text-muted">
          New to FitSync? <Link to="/register" className="font-semibold text-lime">Create an account</Link>
        </p>
      </form>
    </main>
  )
}
