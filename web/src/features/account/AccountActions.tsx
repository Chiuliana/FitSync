import { useState } from 'react'
import { useNavigate } from 'react-router'
import { useAuth } from '../../shared/auth/AuthContext'
import { useDeleteAccount, useExportMyData } from './api'

/**
 * The Profile's GDPR actions (ui-design canvas: Profile; FR-30, NFR-03): download my data, and delete my account.
 * Deleting asks for the password in a confirmation dialog, because nothing can bring the data back.
 */
export function AccountActions() {
  const { signOut } = useAuth()
  const navigate = useNavigate()
  const exportData = useExportMyData()
  const remove = useDeleteAccount()
  const [confirming, setConfirming] = useState(false)
  const [password, setPassword] = useState('')

  return (
    <>
      <div className="flex gap-1.5">
        <button type="button" disabled={exportData.isPending} onClick={() => exportData.mutate()}
          className="h-12 flex-1 rounded-full bg-surface text-sm disabled:opacity-60">
          {exportData.isPending ? 'Preparing…' : 'Export my data'}
        </button>
        <button type="button" onClick={() => setConfirming(true)}
          className="h-12 flex-1 rounded-full border-[1.5px] border-danger/40 text-sm text-danger">
          Delete account
        </button>
      </div>
      {exportData.error && <p role="alert" className="px-2 text-xs text-danger">{exportData.error.message}</p>}
      <span className="px-2 text-xs text-muted">Your data as a JSON file, from every part of FitSync.</span>

      {confirming && (
        <div role="alertdialog" aria-modal="true" aria-labelledby="delete-title" aria-describedby="delete-text"
          className="fixed inset-0 z-50 flex items-end justify-center bg-black/60 p-4 sm:items-center">
          <form onSubmit={(event) => {
            event.preventDefault()
            remove.mutate(password, { onSuccess: () => { signOut(); navigate('/login', { replace: true }) } })
          }} className="flex w-full max-w-[400px] flex-col gap-3 rounded-[28px] bg-surface p-5">
            <h2 id="delete-title" className="text-lg font-semibold">Delete your account?</h2>
            <p id="delete-text" className="text-sm text-[#d4d4ce]">
              Your workouts, meals, weigh-ins, friends, challenges and notifications are deleted for good. Export your
              data first if you want to keep a copy.
            </p>
            <label className="flex flex-col gap-1 text-xs text-muted">Password
              <input type="password" autoComplete="current-password" value={password} autoFocus
                onChange={(event) => setPassword(event.target.value)}
                className="h-11 rounded-xl bg-ground px-3 text-sm text-chalk outline-none focus:ring-1 focus:ring-lime" />
            </label>
            {remove.error && <p role="alert" className="text-sm text-danger">{remove.error.message}</p>}
            <div className="flex gap-2">
              <button type="button" onClick={() => { setConfirming(false); setPassword(''); remove.reset() }}
                className="h-11 flex-1 rounded-full bg-line text-sm">Keep my account</button>
              <button type="submit" disabled={password.length === 0 || remove.isPending}
                className="h-11 flex-1 rounded-full bg-danger text-sm font-semibold text-ground disabled:opacity-50">
                Delete for good
              </button>
            </div>
          </form>
        </div>
      )}
    </>
  )
}
