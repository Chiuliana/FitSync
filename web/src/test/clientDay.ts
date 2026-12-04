import { addDays, localToday } from '../shared/dates'
import type { Dashboard, PlanAssignment, WeightDay } from '../features/today/types'
import type { Handler } from './fakeBackend'

/**
 * A client's day as the backend would answer it, for the Today and Body metrics screen tests: every endpoint those
 * screens read, with values a test can override one at a time.
 */

export const TODAY = localToday()
/** Monday of this week: the weekly report runs Monday to Sunday. */
export const MONDAY = addDays(TODAY, -((new Date().getDay() + 6) % 7))
export const BENCH = 'ex-bench'

export const URL = {
  dashboard: `GET /api/v1/dashboard?date=${TODAY}`,
  week: `GET /api/v1/reports/weekly?date=${TODAY}`,
  plan: 'GET /api/v1/me/plan',
  target: 'GET /api/v1/nutrition/target',
  notifications: 'GET /api/v1/notifications',
  privacy: 'GET /api/v1/me/privacy',
  exercises: 'GET /api/v1/exercises',
  coaches: 'GET /api/v1/me/coaches',
  profile: 'GET /api/v1/me/profile',
  benchSuggestion: `GET /api/v1/exercises/${BENCH}/suggestion`,
  weights: (days: number) => `GET /api/v1/body-weight?from=${addDays(TODAY, -(days - 1))}&to=${TODAY}`,
}

export function dashboard(part: Partial<Dashboard> = {}): Dashboard {
  return {
    date: TODAY,
    goal: 'CUT',
    nutrition: { kcal: 1650.4, proteinG: 120.4, carbsG: 150, fatG: 55.6, targetKcal: 2000, remainingKcal: 350,
      waterMl: 1250, targetWaterMl: 2500 },
    training: { workouts: 0, workingSets: 0, volumeKg: 0 },
    weight: { date: addDays(TODAY, -1), kg: 80, average7dKg: 80.4 },
    ...part,
  }
}

/** This week with a workout on each of `trainedDays` (0 = Monday). */
export function week(trainedDays: number[]) {
  const rows = Array.from({ length: 7 }, (_, index) => ({
    label: '', from: addDays(MONDAY, index), workouts: trainedDays.includes(index) ? 1 : 0,
  }))
  return { from: MONDAY, to: addDays(MONDAY, 6), summary: { workouts: trainedDays.length }, rows }
}

export const PLAN: PlanAssignment = {
  coachId: 'c1',
  startDate: MONDAY,
  plan: {
    name: 'Strength 3×',
    weeks: [{
      number: 1,
      days: [
        { id: 'd1', name: 'Pull Day A', exercises: [] },
        { id: 'd2', name: 'Push Day A', exercises: [{ id: 'pe1', exerciseId: BENCH, sets: 4, minReps: 6, maxReps: 8 }] },
        { id: 'd3', name: 'Legs Day A', exercises: [] },
      ],
    }],
  },
}

/** `days` days of weight ending today; `points` sets [kg, 7-day average] by day index (0 = the first day). */
export function weights(days: number, points: Record<number, [number | null, number | null]>): { days: WeightDay[] } {
  return {
    days: Array.from({ length: days }, (_, index) => {
      const [kg, average7dKg] = points[index] ?? [null, null]
      return { date: addDays(TODAY, index - (days - 1)), kg, average7dKg }
    }),
  }
}

const notFound = (code: string) => () => ({ status: 404, body: { detail: 'Not found', code } })

/** Every endpoint of the day: a client with a plan, a target and two unread notifications, unless overridden. */
export function clientDay(overrides: Record<string, Handler> = {}): Record<string, Handler> {
  return {
    [URL.dashboard]: () => ({ status: 200, body: dashboard() }),
    [URL.week]: () => ({ status: 200, body: week([0]) }),
    [URL.plan]: () => ({ status: 200, body: PLAN }),
    [URL.target]: () => ({ status: 200, body: { kcal: 2000, proteinG: 150, carbsG: 200, fatG: 60, waterMl: 2500 } }),
    [URL.notifications]: () => ({ status: 200, body: [{ id: 'n1', read: false }, { id: 'n2', read: false },
      { id: 'n3', read: true }] }),
    [URL.privacy]: () => ({ status: 200, body: { visibility: { WEIGHT: 'COACH', PHOTOS: 'PRIVATE',
      WORKOUTS: 'FRIENDS', NUTRITION: 'PRIVATE' } } }),
    [URL.exercises]: () => ({ status: 200, body: [{ id: BENCH, name: 'Barbell Bench Press', muscleGroup: 'CHEST',
      equipment: 'BARBELL', type: 'STRENGTH', weightStepKg: 2.5 }] }),
    [URL.benchSuggestion]: () => ({ status: 200, body: { id: 's1', exerciseId: BENCH, weightKg: 82.5, targetReps: 6,
      reason: 'INCREASE', status: 'PROPOSED', proposedWeightKg: 82.5, proposedReps: 6 } }),
    [URL.weights(30)]: () => ({ status: 200, body: weights(30, { 0: [81, 81], 28: [80, 80.4] }) }),
    [URL.coaches]: () => ({ status: 200, body: [] }),
    [URL.profile]: () => ({ status: 200, body: PROFILE }),
    ...overrides,
  }
}

/** The client's profile: a 30-year-old woman, 168 cm, moderately active, cutting. */
export const PROFILE = { userId: 'u1', birthDate: addDays(TODAY, -30 * 365 - 7), age: 30, sex: 'FEMALE', heightCm: 168,
  activityLevel: 'MODERATE', goal: 'CUT' }

export const NO_PLAN = notFound('coaching.assignment.not-found')
export const NO_PROFILE = notFound('identity.profile.not-found')
export const NO_TARGET = notFound('nutrition.target.not-set')
