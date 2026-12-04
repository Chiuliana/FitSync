import { weeklyTotals } from './compareWeeks'
import type { UserProgress } from './types'

export interface FriendStats {
  workouts: number
  volumeKg: number
  /** Of the last four weeks, how many had at least one workout. */
  activeWeeks: number
  /** Personal records set in the last 30 days that still stand (FR-21). */
  records: number
}

/** A friend's last 30 days, from the workouts the privacy Proxy lets the viewer see. */
export function friendStats(recent: UserProgress['workouts']['recent'], today: string): FriendStats {
  return {
    workouts: recent.length,
    volumeKg: recent.reduce((sum, workout) => sum + workout.volumeKg, 0),
    activeWeeks: weeklyTotals(recent, today).filter((week) => week.workouts > 0).length,
    records: recent.reduce((sum, workout) => sum + (workout.personalRecords ?? 0), 0),
  }
}
