/** `GET /api/v1/reports/{weekly|monthly}` (FR-27), built on the backend by the Template Method `ReportGenerator`. */
export type ReportPeriod = 'weekly' | 'monthly'

export interface Report {
  kind: string
  title: string
  clientId: string
  from: string
  to: string
  summary: {
    days: number
    workouts: number
    trainingDays: number
    workingSets: number
    volumeKg: number
    daysWithFood: number
    daysOnCalorieTarget: number
    averageKcal: number | null
    averageWaterMl: number | null
    weightStartKg: number | null
    weightEndKg: number | null
    weightChangeKg: number | null
  }
  /** One row per day of a week, or per calendar week of a month. */
  rows: {
    label: string
    from: string
    to: string
    workouts: number
    workingSets: number
    volumeKg: number
    averageKcal: number | null
    averageWaterMl: number | null
    weightKg: number | null
  }[]
  notes: string[]
}

/** The parts of the calorie target a report is compared with. */
export interface ReportTarget {
  goal: 'CUT' | 'BULK' | 'MAINTAIN'
  kcal: number
  waterMl: number
}
