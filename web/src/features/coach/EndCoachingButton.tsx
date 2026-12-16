import { useState } from 'react'
import { useEndCoaching } from './api'

interface EndCoachingButtonProps {
  linkId: string
  /** The other person: the client's coach, or the coach's client. */
  name: string
  /** What ending means for the one who reads it. */
  consequence: string
}

/** Ends the coaching after a confirmation (FR-17); the client and the coach both have it. */
export function EndCoachingButton({ linkId, name, consequence }: EndCoachingButtonProps) {
  const [asking, setAsking] = useState(false)
  const end = useEndCoaching()
  const question = `End coaching with ${name}?`
  return (
    <>
      <button type="button" aria-label={`End coaching with ${name}`} onClick={() => setAsking(true)}
        className="h-9 shrink-0 rounded-full border border-danger/40 px-3.5 text-[13px] text-danger">
        End
      </button>
      {asking && (
        <div role="alertdialog" aria-modal="true" aria-label={question}
          className="fixed inset-0 z-50 flex items-end justify-center bg-black/60 p-4 sm:items-center">
          <div className="flex w-full max-w-[400px] flex-col gap-3 rounded-[28px] bg-surface p-5 text-left">
            <h2 className="text-lg font-semibold">{question}</h2>
            <p className="text-sm text-[#d4d4ce]">{consequence}</p>
            {end.error && <p role="alert" className="text-sm text-danger">{end.error.message}</p>}
            <div className="flex gap-2">
              <button type="button" autoFocus onClick={() => { setAsking(false); end.reset() }}
                className="h-11 flex-1 rounded-full bg-line text-sm">Cancel</button>
              <button type="button" disabled={end.isPending}
                onClick={() => end.mutate(linkId, { onSuccess: () => setAsking(false) })}
                className="h-11 flex-1 rounded-full bg-danger text-sm font-semibold text-ground disabled:opacity-60">
                End coaching
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  )
}
