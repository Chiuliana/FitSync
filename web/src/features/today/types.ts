/** The shapes of the backend answers the Today and Body metrics screens read (null when not known). */

/** `GET /api/v1/dashboard?date=` (FR-26, the Facade). */
export interface Dashboard {
  date: string
  /** CUT, BULK or MAINTAIN; null until the profile is filled in. */
  goal: string | null
  nutrition: {
    kcal: number
    proteinG: number
    carbsG: number
    fatG: number
    /** Null until the client sets a target, and so are the other targets. */
    targetKcal: number | null
    /** Negative when the target was passed. */
    remainingKcal: number | null
    waterMl: number
    targetWaterMl: number | null
  }
  training: { workouts: number; workingSets: number; volumeKg: number }
  /** The latest weigh-in of the last 30 days; null when there is none. */
  weight: { date: string; kg: number; average7dKg: number } | null
}

/** One day of `GET /api/v1/body-weight` (FR-15). */
export interface WeightDay {
  date: string
  /** Null on a day without a weigh-in. */
  kg: number | null
  /** Null when the whole week before had no weigh-in. */
  average7dKg: number | null
}

export interface WeightHistory {
  from: string
  to: string
  days: WeightDay[]
}

/** `GET /api/v1/reports/weekly?date=` (FR-27): the week from Monday to Sunday, one row per day. */
export interface WeekReport {
  from: string
  to: string
  summary: { workouts: number }
  rows: { label: string; from: string; workouts: number }[]
}

/** `GET /api/v1/me/plan` (FR-17): the client's own copy of the plan their coach assigned. */
export interface PlanAssignment {
  coachId: string
  startDate: string
  plan: {
    name: string
    weeks: PlanWeek[]
  }
}

export interface PlanWeek {
  number: number
  days: PlanDay[]
}

export interface PlanDay {
  id: string
  name: string
  exercises: { id: string; exerciseId: string; sets: number; minReps: number; maxReps: number }[]
}

/** `GET /api/v1/nutrition/target` (FR-12, FR-13): the daily targets, macros included. */
export interface DailyTarget {
  kcal: number
  proteinG: number
  carbsG: number
  fatG: number
  waterMl: number
}

/** One entry of `GET /api/v1/notifications` (FR-24). */
export interface NotificationItem {
  id: string
  read: boolean
}

/** `GET /api/v1/me/privacy` (FR-20): who may see each kind of data. */
export type VisibilityLevel = 'PRIVATE' | 'COACH' | 'FRIENDS' | 'PUBLIC'

export interface PrivacySettings {
  visibility: Record<'WEIGHT' | 'PHOTOS' | 'WORKOUTS' | 'NUTRITION', VisibilityLevel>
}
