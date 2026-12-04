import type { ReportTarget } from './types'

/** 20600 → "20.6 t", 850 → "850 kg": tonnes once there is a tonne. */
export function volume(kg: number): string {
  return kg >= 1000 ? `${(Math.round(kg / 100) / 10).toFixed(1)} t` : `${Math.round(kg)} kg`
}

/** The change against the period before, in whole percent; nothing when there was no volume before. */
export function changePercent(now: number, before: number): number | null {
  return before > 0 ? Math.round(((now - before) / before) * 100) : null
}

/** +0.15 → "+0.15 kg", −0.4 → "−0.4 kg", 0 → "±0 kg" (a real minus sign). */
export function signedKg(kg: number): string {
  const amount = String(Math.round(Math.abs(kg) * 100) / 100)
  return `${kg > 0 ? '+' : kg < 0 ? '−' : '±'}${amount} kg`
}

/**
 * Whether the weight moved the way the goal wants: down for a cut, up for a bulk, within half a kilo for maintaining.
 * A change of exactly zero is on track only when maintaining.
 */
export function onTrack(goal: ReportTarget['goal'], changeKg: number): boolean {
  switch (goal) {
    case 'CUT':
      return changeKg < 0
    case 'BULK':
      return changeKg > 0
    default:
      return Math.abs(changeKg) <= 0.5
  }
}

/** A share of a target in whole percent, at most 100 for a bar's width. */
export function barPercent(value: number, target: number): number {
  return target > 0 ? Math.min(100, Math.round((value / target) * 100)) : 0
}

/** 2150 → "2.2 L" (one decimal, as the design writes litres). */
export function litres(ml: number): string {
  return `${(Math.round(ml / 100) / 10).toFixed(1)} L`
}
