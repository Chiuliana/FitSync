import { useMutation, useQueries, useQuery, useQueryClient } from '@tanstack/react-query'
import { apiDownload, saveFile } from '../../shared/api/client'
import { useAuth } from '../../shared/auth/AuthContext'
import type { Report, ReportPeriod } from '../reports/types'
import type { Draft } from './planDraft'
import type { PlanTemplate, PlanTemplateSummary } from './types'

const TEMPLATES_KEY = ['coach', 'templates']

/** The coach's plan templates (FR-17). */
export function useTemplates() {
  const { api } = useAuth()
  return useQuery({ queryKey: TEMPLATES_KEY, queryFn: () => api<PlanTemplateSummary[]>('/api/v1/coach/templates') })
}

export function useTemplate(id: string | null) {
  const { api } = useAuth()
  return useQuery({
    queryKey: [...TEMPLATES_KEY, id],
    queryFn: () => api<PlanTemplate>(`/api/v1/coach/templates/${id}`),
    enabled: id !== null,
  })
}

export function useCreateTemplate() {
  const { api } = useAuth()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (draft: Draft) => api<PlanTemplate>('/api/v1/coach/templates', {
      method: 'POST',
      body: { name: draft.name.trim(), weeks: draft.weeks.map((week) => ({
        days: week.days.map((day) => ({ name: day.name.trim(), exercises: day.exercises })) })) },
    }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: TEMPLATES_KEY }),
  })
}

export interface Assignment {
  templateId: string
  clientId: string
  startDate: string
  /** The client's own prescriptions where they differ from the template, by the plan exercise's id. */
  changes: { planExerciseId: string; sets: number; minReps: number; maxReps: number }[]
}

/**
 * Assigns a template to a client (FR-17): the backend clones it (the Prototype pattern) and applies the changes to
 * the clone only, so the template itself stays as it is.
 */
export function useAssignTemplate() {
  const { api } = useAuth()
  return useMutation({
    mutationFn: ({ templateId, ...body }: Assignment) =>
      api(`/api/v1/coach/templates/${templateId}/assign`, { method: 'POST', body }),
  })
}

/** A client's weekly or monthly report for their coach (FR-27): `CoachClientReport` checks the link. */
export function useClientReport(clientId: string | null, period: ReportPeriod, date: string) {
  const { api } = useAuth()
  return useQuery({
    queryKey: ['coach', 'report', clientId, period, date],
    queryFn: () => api<Report>(`/api/v1/reports/${period}?clientId=${clientId}&date=${date}`),
    enabled: clientId !== null,
  })
}

/** Several weekly reports at once, one per date, for the volume chart. */
export function useClientWeeks(clientId: string | null, dates: string[]) {
  const { api } = useAuth()
  return useQueries({
    queries: dates.map((date) => ({
      queryKey: ['coach', 'report', clientId, 'weekly', date],
      queryFn: () => api<Report>(`/api/v1/reports/weekly?clientId=${clientId}&date=${date}`),
      enabled: clientId !== null,
    })),
  })
}

/** The client's report as CSV (FR-28); PDF is future work. */
export function useExportClientCsv() {
  const { session } = useAuth()
  return useMutation({
    mutationFn: async ({ clientId, period, date }: { clientId: string; period: ReportPeriod; date: string }) =>
      saveFile(await apiDownload(`/api/v1/reports/export?format=csv&period=${period}&clientId=${clientId}&date=${date}`, session?.token)),
  })
}
