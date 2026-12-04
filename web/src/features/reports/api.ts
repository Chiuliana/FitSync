import { useQuery } from '@tanstack/react-query'
import { orNone } from '../../shared/api/client'
import { useAuth } from '../../shared/auth/AuthContext'
import type { Report, ReportPeriod, ReportTarget } from './types'

/** The weekly or monthly report around `date` (FR-27); the same cache as the profile's summaries. */
export function useFullReport(period: ReportPeriod, date: string) {
  const { api } = useAuth()
  return useQuery({
    queryKey: ['report', period, date],
    queryFn: () => api<Report>(`/api/v1/reports/${period}?date=${date}`),
  })
}

/** The calorie target to compare with (FR-12), or `null` before there is one. */
export function useReportTarget() {
  const { api } = useAuth()
  return useQuery({
    queryKey: ['nutrition-target'],
    queryFn: () => orNone(api<ReportTarget>('/api/v1/nutrition/target')),
  })
}
