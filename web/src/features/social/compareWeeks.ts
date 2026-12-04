import { addDays, daysBetween, localToday } from '../../shared/dates'

/** One week of the friend comparison: how many workouts and how many kilograms lifted. */
export interface WeekTotals {
  label: string
  workouts: number
  volumeKg: number
}

export const WEEKS = 4

/**
 * Splits the workouts of the last four weeks into weeks that end today ("Now" is the last seven days, then W3, W2,
 * W1 going back), as the Social design's chart shows them. Older workouts are left out. The progress endpoint gives
 * 30 days, enough for 28.
 */
export function weeklyTotals(workouts: { completedAt: string; volumeKg: number }[], today: string): WeekTotals[] {
  const weeks: WeekTotals[] = Array.from({ length: WEEKS }, (_, index) => ({
    label: index === WEEKS - 1 ? 'Now' : `W${index + 1}`,
    workouts: 0,
    volumeKg: 0,
  }))
  const firstDay = addDays(today, -(WEEKS * 7 - 1))
  for (const workout of workouts) {
    const day = localToday(new Date(workout.completedAt))
    if (day < firstDay || day > today) {
      continue
    }
    const week = weeks[Math.floor(daysBetween(firstDay, day) / 7)]
    week.workouts += 1
    week.volumeKg += workout.volumeKg
  }
  return weeks
}
