/** The shapes of the backend answers the account screens read. */

export type Sex = 'MALE' | 'FEMALE'
export type Goal = 'CUT' | 'BULK' | 'MAINTAIN'
export type ActivityLevel = 'SEDENTARY' | 'LIGHT' | 'MODERATE' | 'ACTIVE' | 'VERY_ACTIVE'
export type Formula = 'MIFFLIN_ST_JEOR' | 'HARRIS_BENEDICT' | 'KATCH_MCARDLE'
export type Role = 'CLIENT' | 'COACH'

/** `GET /api/v1/me/profile` (FR-03). */
export interface Profile {
  birthDate: string
  age: number
  sex: Sex
  heightCm: number
  activityLevel: ActivityLevel
  goal: Goal
}

/** `PUT /api/v1/me/profile`. */
export interface ProfileChange {
  birthDate: string
  sex: Sex
  heightCm: number
  activityLevel: ActivityLevel
  goal: Goal
}

/** The parts of `GET /api/v1/nutrition/target` (FR-12) the profile screens use. */
export interface TargetChoice {
  formula: Formula
  bodyFatPercent: number | null
}

export type NotificationType =
  | 'NEW_PLAN'
  | 'PERSONAL_RECORD'
  | 'PROGRESSION_SUGGESTION'
  | 'CHALLENGE_INVITATION'
  | 'CHALLENGE_FINISHED'

/** One entry of `GET /api/v1/notifications` (FR-24), the newest first. */
export interface AppNotification {
  id: string
  type: NotificationType
  title: string
  body: string
  createdAt: string
  read: boolean
}

/** The parts of `GET /api/v1/reports/{weekly|monthly}` (FR-27) the profile shows. */
export interface ReportSummary {
  title: string
  from: string
  to: string
  summary: { workouts: number; weightChangeKg: number | null }
  rows: { averageKcal: number | null }[]
}
