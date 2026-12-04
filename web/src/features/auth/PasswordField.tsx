import { useState } from 'react'
import { EyeIcon, LockIcon } from '../../shared/ui/icons'

interface PasswordFieldProps {
  value: string
  onChange: (value: string) => void
  autoComplete: 'current-password' | 'new-password'
}

/** The password input of the design (ui-design canvas: Login, Register), with a button that shows what was typed. */
export function PasswordField({ value, onChange, autoComplete }: PasswordFieldProps) {
  const [shown, setShown] = useState(false)
  return (
    <label className="flex h-14 items-center gap-3 rounded-full border border-line bg-ground pr-2 pl-[18px] focus-within:border-lime focus-within:text-lime">
      <span className="text-muted"><LockIcon size={18} /></span>
      <span className="sr-only">Password</span>
      <input type={shown ? 'text' : 'password'} autoComplete={autoComplete} required value={value}
        onChange={(event) => onChange(event.target.value)} placeholder="Password"
        className="min-w-0 flex-1 bg-transparent text-base text-chalk outline-none placeholder:text-[#8a8a83]" />
      <button type="button" aria-label={shown ? 'Hide password' : 'Show password'} aria-pressed={shown}
        onClick={() => setShown((now) => !now)}
        className="flex size-10 items-center justify-center rounded-full bg-[#1e1f23] text-muted">
        <EyeIcon size={18} />
      </button>
    </label>
  )
}
