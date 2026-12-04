import { describe, expect, it } from 'vitest'
import { friendStats } from './friendStats'

describe("a friend's last 30 days", () => {
  it('counts the workouts, the volume and the weeks with training', () => {
    const today = '2026-12-04'
    const recent = [
      { id: 'w1', completedAt: '2026-12-03T18:00:00Z', volumeKg: 14200 },
      { id: 'w2', completedAt: '2026-12-01T18:00:00Z', volumeKg: 11800 },
      { id: 'w3', completedAt: '2026-11-18T18:00:00Z', volumeKg: 9000 },
    ]

    expect(friendStats(recent, today)).toEqual({ workouts: 3, volumeKg: 35000, activeWeeks: 2, records: 0 })
    expect(friendStats([], today)).toEqual({ workouts: 0, volumeKg: 0, activeWeeks: 0, records: 0 })
  })
})
