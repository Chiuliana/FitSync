import { describe, expect, it } from 'vitest'
import { weeklyTotals } from './compareWeeks'

/** A workout completed at noon (local time) on `day`. */
function workout(day: string, volumeKg: number) {
  const [year, month, date] = day.split('-').map(Number)
  return { completedAt: new Date(year, month - 1, date, 12).toISOString(), volumeKg }
}

describe('the weeks of the friend comparison', () => {
  it('puts each workout in its week, with "Now" as the last seven days', () => {
    const weeks = weeklyTotals([
      workout('2026-12-30', 3000),             // today: Now
      workout('2026-12-24', 2000),             // six days ago: still Now
      workout('2026-12-23', 1500),             // seven days ago: W3
      workout('2026-12-03', 1000),             // 27 days ago: W1
    ], '2026-12-30')

    expect(weeks.map((week) => week.label)).toEqual(['W1', 'W2', 'W3', 'Now'])
    expect(weeks.map((week) => week.workouts)).toEqual([1, 0, 1, 2])
    expect(weeks.map((week) => week.volumeKg)).toEqual([1000, 0, 1500, 5000])
  })

  it('leaves out workouts older than four weeks', () => {
    expect(weeklyTotals([workout('2026-12-02', 1000)], '2026-12-30').every((week) => week.workouts === 0)).toBe(true)
  })
})
