import { useState, type FormEvent } from 'react'
import { Link, Navigate, useNavigate } from 'react-router'
import { useAuth } from '../../shared/auth/AuthContext'
import { BackIcon } from '../../shared/ui/icons'
import { PasswordField } from '../auth/PasswordField'
import { useRegister } from './api'
import type { Role } from './types'

const ROLES: { role: Role; label: string; note: string }[] = [
  { role: 'CLIENT', label: 'Client', note: 'I train and track' },
  { role: 'COACH', label: 'Coach', note: 'I guide clients' },
]

/** The backend's minimum (FR-01, NFR-01); the strength bar fills a quarter for each rule met. */
const MIN_PASSWORD = 8

/**
 * Create account (ui-design canvas: Register; FR-01, FR-02): client or coach, email, password with a strength bar,
 * and consent. The account is created and signed in at once; a client then fills in the profile (step 2 of 3), a
 * coach goes straight to their page. The backend keeps no display name, so the design's "Full name" is left out.
 */
export function RegisterPage() {
  const { session } = useAuth()
  const navigate = useNavigate()
  const register = useRegister()
  const [role, setRole] = useState<Role>('CLIENT')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [agreed, setAgreed] = useState(false)
  const strength = passwordStrength(password)

  if (session && !register.isPending && !register.isSuccess) {
    return <Navigate to="/" replace />
  }

  function submit(event: FormEvent) {
    event.preventDefault()
    register.mutate({ email, password, role }, {
      onSuccess: (signedIn) => navigate(signedIn.role === 'CLIENT' ? '/onboarding' : '/', { replace: true }),
    })
  }

  return (
    <main className="relative mx-auto flex min-h-dvh max-w-[390px] flex-col gap-3.5 overflow-hidden px-5 pt-6 pb-7">
      <div aria-hidden="true"
        className="absolute -top-40 -right-36 size-[380px] rounded-full bg-[radial-gradient(circle,#335a10_0%,rgba(15,16,18,0)_70%)]" />
      <div className="relative flex items-center justify-between">
        <Link to="/login" aria-label="Back to sign in" className="flex size-11 items-center justify-center rounded-full bg-surface text-chalk">
          <BackIcon size={18} />
        </Link>
        {role === 'CLIENT' && <span className="text-[13px] text-muted">Step 1 of 3</span>}
      </div>
      <h1 className="font-display relative mt-2 text-[32px] leading-[1.05] font-bold tracking-[-0.02em]">
        Create your<br /><span className="text-lime">FitSync</span> account
      </h1>

      <form onSubmit={submit} noValidate className="relative flex flex-1 flex-col gap-3.5">
        <div className="flex flex-col gap-2" role="group" aria-label="I am a">
          <span className="text-xs text-muted">I am a</span>
          <div className="grid grid-cols-2 gap-2">
            {ROLES.map((option) => {
              const on = option.role === role
              return (
                <button key={option.role} type="button" aria-pressed={on} onClick={() => setRole(option.role)}
                  className={`flex h-[72px] flex-col items-start justify-center gap-0.5 rounded-3xl px-4 ${
                    on ? 'bg-lime text-ground' : 'bg-surface text-chalk'}`}>
                  <b className="text-[15px]">{option.label}</b>
                  <span className={`text-xs ${on ? 'text-[#2a3a0e]' : 'text-muted'}`}>{option.note}</span>
                </button>
              )
            })}
          </div>
        </div>

        <label className="flex flex-col gap-1.5 text-xs text-muted">
          Email
          <input type="email" autoComplete="email" required value={email} placeholder="you@example.com"
            onChange={(event) => setEmail(event.target.value)}
            className="h-[54px] rounded-full border border-line bg-surface px-5 text-base text-chalk outline-none placeholder:text-[#8a8a83] focus:border-lime" />
        </label>
        <div className="flex flex-col gap-1.5">
          <span className="text-xs text-muted" aria-hidden="true">Password</span>
          <PasswordField value={password} onChange={setPassword} autoComplete="new-password" />
          <div role="img" aria-label={`Password strength: ${strength.label}`} className="flex gap-1">
            {[1, 2, 3, 4].map((level) => (
              <span key={level} className={`h-1 flex-1 rounded-sm ${level <= strength.score ? 'bg-lime' : 'bg-line'}`} />
            ))}
          </div>
          <span className="text-xs text-muted">At least {MIN_PASSWORD} characters.</span>
        </div>
        <label className="flex items-start gap-2.5 text-[13px] leading-[1.45] text-muted">
          <input type="checkbox" checked={agreed} onChange={(event) => setAgreed(event.target.checked)}
            className="mt-px size-[18px] flex-none accent-lime" />
          I agree to the terms and to the processing of my health data.
        </label>

        {register.error && <p role="alert" className="text-sm text-danger">{register.error.message}</p>}
        <button type="submit" disabled={register.isPending || !email || password.length < MIN_PASSWORD || !agreed}
          className="mt-auto h-[58px] rounded-full bg-lime text-base font-bold text-ground disabled:opacity-60">
          {register.isPending ? 'Creating your account…' : 'Create account'}
        </button>
        <p className="text-center text-sm text-muted">
          Already have one? <Link to="/login" className="font-semibold text-lime">Sign in</Link>
        </p>
      </form>
    </main>
  )
}

/** 0–4: long enough, then each of a capital, a digit and a symbol adds one. */
function passwordStrength(password: string): { score: number; label: string } {
  if (password.length < MIN_PASSWORD) {
    return { score: password ? 1 : 0, label: password ? 'too short' : 'empty' }
  }
  const score = 1 + [/[A-Z]/, /\d/, /[^A-Za-z0-9]/].filter((rule) => rule.test(password)).length
  return { score, label: ['', 'weak', 'fair', 'good', 'strong'][score] }
}
