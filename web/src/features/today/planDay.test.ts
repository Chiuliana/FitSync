import { describe, expect, it } from 'vitest'
import { nextPlanDay } from './planDay'
import type { PlanAssignment, PlanDay } from './types'

function day(name: string): PlanDay {
  return { id: name, name, exercises: [] }
}

const PLAN: PlanAssignment = {
  coachId: 'c1',
  startDate: '2026-12-07',
  plan: {
    name: 'Strength 3×',
    weeks: [
      { number: 1, days: [day('Push A'), day('Pull A'), day('Legs A')] },
      { number: 2, days: [day('Push B'), day('Pull B')] },
    ],
  },
}

describe('the next plan day', () => {
  it('is the first day of week 1 at the start', () => {
    expect(nextPlanDay(PLAN, '2026-12-07', 0)).toEqual({ weekNumber: 1, dayNumber: 1, day: day('Push A'),
      daysPerWeek: 3 })
  })

  it('follows the workouts done this week', () => {
    expect(nextPlanDay(PLAN, '2026-12-09', 2)?.day.name).toBe('Legs A')
  })

  it('moves to the next week after seven days, and starts over after the last week', () => {
    expect(nextPlanDay(PLAN, '2026-12-14', 0)).toMatchObject({ weekNumber: 2, daysPerWeek: 2 })
    expect(nextPlanDay(PLAN, '2026-12-21', 0)?.weekNumber).toBe(1)
  })

  it('starts the week over when every day of it is done', () => {
    expect(nextPlanDay(PLAN, '2026-12-14', 2)?.day.name).toBe('Push B')
  })

  it('is week 1 before the start date, and nothing for an empty plan', () => {
    expect(nextPlanDay(PLAN, '2026-12-06', 0)?.weekNumber).toBe(1)
    expect(nextPlanDay({ ...PLAN, plan: { name: 'Empty', weeks: [] } }, '2026-12-07', 0)).toBeNull()
  })
})
