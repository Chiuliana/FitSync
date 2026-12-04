import { useEffect, useState } from 'react'
import { ChevronDownIcon } from '../../shared/ui/icons'
import { ExerciseIllustration } from './ExerciseIllustration'

const RADIUS = 132
const CIRCUMFERENCE = 2 * Math.PI * RADIUS
const NUDGE = 15

interface RestTimerProps {
  /** "Set 2 done · Bench Press" */
  title: string
  /** "82.5 kg × 8 reps", the set the client goes back to. */
  upNext: string
  equipment: string
  seconds?: number
  onClose: () => void
}

/**
 * The rest between sets (ui-design canvas: RestTimer): a ring that empties as the rest runs out, ±15 s, pause, and
 * the next set. It runs in the browser only; the phone vibrates when the rest is over, where it can. Closing it in
 * any way goes back to the set.
 */
export function RestTimer({ title, upNext, equipment, seconds = 90, onClose }: RestTimerProps) {
  const [total, setTotal] = useState(seconds)
  const [left, setLeft] = useState(seconds)
  const [running, setRunning] = useState(true)

  useEffect(() => {
    if (!running || left === 0) {
      return
    }
    const tick = setTimeout(() => setLeft((now) => Math.max(0, now - 1)), 1000)
    return () => clearTimeout(tick)
  }, [running, left])

  useEffect(() => {
    if (left === 0) {
      navigator.vibrate?.(300)
    }
  }, [left])

  const fraction = total > 0 ? left / total : 0
  const status = left === 0 ? 'time to lift' : running ? 'resting' : 'paused'

  return (
    <div role="dialog" aria-modal="true" aria-label="Rest timer"
      className="fixed inset-0 z-50 overflow-y-auto bg-ground">
      <div aria-hidden="true" className="absolute inset-0 bg-[radial-gradient(70%_45%_at_50%_42%,#2c4e0e_0%,#13190c_55%,#0f1012_85%)]" />
      <div className="relative mx-auto flex min-h-dvh max-w-[390px] flex-col items-center gap-4 px-5 pt-6 pb-6">
        <div className="flex w-full items-center justify-between">
          <button type="button" aria-label="Back to the workout" onClick={onClose}
            className="flex size-11 items-center justify-center rounded-full bg-chalk/8 text-chalk">
            <ChevronDownIcon size={18} />
          </button>
          <span className="text-[13px] tracking-[0.12em] text-[#d4d4ce] uppercase">Rest</span>
          <span className="size-11" />
        </div>
        <span className="text-sm text-muted">{title}</span>

        <div className="relative size-[300px]">
          <svg width="300" height="300" viewBox="0 0 300 300" role="img" aria-label={`${clock(left)} of rest left`}>
            <circle cx="150" cy="150" r={RADIUS} fill="none" stroke="#1e2617" strokeWidth="18" />
            <circle cx="150" cy="150" r={RADIUS} fill="none" stroke="#b2ee37" strokeWidth="18" strokeLinecap="round"
              strokeDasharray={`${(CIRCUMFERENCE * fraction).toFixed(1)} ${CIRCUMFERENCE.toFixed(1)}`}
              transform="rotate(-90 150 150)" />
          </svg>
          <div className="absolute inset-0 flex flex-col items-center justify-center gap-0.5">
            <b className="font-display text-[92px] leading-none font-extrabold tracking-[-0.04em]">{clock(left)}</b>
            <span className="text-[13px] text-muted">of {clock(total)} · {status}</span>
          </div>
        </div>

        <div className="flex items-center gap-[18px]">
          <button type="button" aria-label="Subtract 15 seconds" onClick={() => setLeft((now) => Math.max(0, now - NUDGE))}
            className="size-16 rounded-full bg-surface text-[15px] font-semibold">−15</button>
          <button type="button" aria-label={running ? 'Pause' : 'Resume'} onClick={() => setRunning((now) => !now)}
            className="flex size-[84px] items-center justify-center rounded-full bg-lime text-ground">
            {running ? (
              <svg width="28" height="28" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                <rect x="6" y="5" width="4" height="14" rx="1" /><rect x="14" y="5" width="4" height="14" rx="1" />
              </svg>
            ) : (
              <svg width="28" height="28" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true"><path d="M7 4l13 8-13 8z" /></svg>
            )}
          </button>
          <button type="button" aria-label="Add 15 seconds"
            onClick={() => { setLeft((now) => now + NUDGE); setTotal((now) => Math.max(now, left + NUDGE)) }}
            className="size-16 rounded-full bg-surface text-[15px] font-semibold">+15</button>
        </div>

        <div className="mt-auto flex w-full flex-col gap-3">
          <div className="flex items-center gap-3 rounded-3xl border border-[#26301a] bg-surface/90 p-3">
            <span className="flex h-[52px] w-16 items-center justify-center rounded-2xl bg-[#222327]">
              <ExerciseIllustration equipment={equipment} className="h-10 w-14" />
            </span>
            <span className="flex flex-1 flex-col gap-0.5">
              <span className="text-xs text-muted">Up next</span>
              <b className="text-base">{upNext}</b>
            </span>
          </div>
          <div className="flex gap-2.5">
            <button type="button" onClick={onClose}
              className="h-14 flex-1 rounded-full border-[1.5px] border-[#3a3b40] text-[15px] font-semibold">Skip rest</button>
            <button type="button" onClick={onClose}
              className="h-14 flex-1 rounded-full bg-chalk text-[15px] font-bold text-ground">Next set</button>
          </div>
        </div>
      </div>
    </div>
  )
}

/** 72 → "1:12" */
export function clock(seconds: number): string {
  return `${Math.floor(seconds / 60)}:${String(seconds % 60).padStart(2, '0')}`
}
