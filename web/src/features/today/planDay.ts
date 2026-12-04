import { daysBetween } from '../../shared/dates'
import type { PlanAssignment, PlanDay } from './types'

/** The plan day that comes next for the client, as the Today card shows it ("Week 3, Day 2 · Push Day A"). */
export interface NextPlanDay {
  weekNumber: number
  dayNumber: number
  day: PlanDay
  /** How many days the plan has in this week: the weekly goal ("2 / 4 workouts"). */
  daysPerWeek: number
}

/**
 * Works out the next plan day from what the backend already has (FR-17): the plan's week from the weeks since its
 * start date (the plan starts over after its last week), and the day from the workouts done this week, so the second
 * workout of the week is the plan's day 2. Before the start date it is week 1.
 */
export function nextPlanDay(assignment: PlanAssignment, today: string, doneThisWeek: number): NextPlanDay | null {
  const weeks = assignment.plan.weeks
  if (weeks.length === 0) {
    return null
  }
  const weeksSinceStart = Math.floor(Math.max(0, daysBetween(assignment.startDate, today)) / 7)
  const week = weeks[weeksSinceStart % weeks.length]
  if (week.days.length === 0) {
    return null
  }
  const dayIndex = doneThisWeek % week.days.length
  return { weekNumber: week.number, dayNumber: dayIndex + 1, day: week.days[dayIndex], daysPerWeek: week.days.length }
}
