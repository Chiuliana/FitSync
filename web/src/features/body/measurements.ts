import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useAuth } from '../../shared/auth/AuthContext'

/** One day's body measurements in cm (FR-14); a part not measured that day is `null`. */
export interface MeasurementDay {
  date: string
  waistCm: number | null
  chestCm: number | null
  armCm: number | null
  thighCm: number | null
}

export type Part = 'waistCm' | 'chestCm' | 'armCm' | 'thighCm'
export const PARTS: { key: Part; label: string }[] = [
  { key: 'waistCm', label: 'Waist' },
  { key: 'chestCm', label: 'Chest' },
  { key: 'armCm', label: 'Arm' },
  { key: 'thighCm', label: 'Thigh' },
]

/** The client's measurements of the last 90 days, the newest first. */
export function useMeasurements() {
  const { api } = useAuth()
  return useQuery({ queryKey: ['body-measurements'], queryFn: () => api<MeasurementDay[]>('/api/v1/body-measurements') })
}

/** Sets the parts given for a day; the others keep their value. */
export function useLogMeasurement() {
  const { api } = useAuth()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (day: { date: string } & Partial<Record<Part, number>>) =>
      api<MeasurementDay>('/api/v1/body-measurements', { method: 'POST', body: day }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['body-measurements'] }),
  })
}

/**
 * For each part, its latest value and the change since the measurement before (newest-first days in). A part never
 * measured is left out.
 */
export function latestByPart(days: MeasurementDay[]): { key: Part; label: string; cm: number; date: string; change: number | null }[] {
  return PARTS.flatMap(({ key, label }) => {
    const measured = days.filter((day) => day[key] !== null)
    if (measured.length === 0) {
      return []
    }
    const latest = measured[0][key]!
    const before = measured[1]?.[key] ?? null
    return [{ key, label, cm: latest, date: measured[0].date,
      change: before === null ? null : Math.round((latest - before) * 10) / 10 }]
  })
}
