import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { apiDownload, apiFetch, orNone, saveFile } from '../../shared/api/client'
import { useAuth } from '../../shared/auth/AuthContext'
import type { PrivacySettings, VisibilityLevel } from '../today/types'
import type { AppNotification, Formula, Profile, ProfileChange, ReportSummary, Role, TargetChoice } from './types'

/** Creates an account (FR-01, FR-02) and signs straight in with it. */
export function useRegister() {
  const { signIn } = useAuth()
  return useMutation({
    mutationFn: async ({ email, password, role }: { email: string; password: string; role: Role }) => {
      await apiFetch('/api/v1/auth/register', { method: 'POST', body: { email, password, role } })
      return signIn(email, password)
    },
  })
}

/** The client's profile (FR-03), or `null` before it is filled in. */
export function useProfile() {
  const { api } = useAuth()
  return useQuery({ queryKey: ['profile'], queryFn: () => orNone(api<Profile>('/api/v1/me/profile')) })
}

/** The formula of the client's calorie target (FR-12), or `null` before there is a target. */
export function useTargetChoice() {
  const { api } = useAuth()
  return useQuery({
    queryKey: ['nutrition-target'],
    queryFn: () => orNone(api<TargetChoice & Record<string, unknown>>('/api/v1/nutrition/target')),
  })
}

export interface ProfileSetup {
  profile: ProfileChange
  /** Today's weigh-in, when the client entered or changed it; the target is computed from the weight. */
  weighIn: { date: string; kg: number } | null
  formula: Formula
  bodyFatPercent: number | null
}

/**
 * Saves the onboarding or a profile edit: the profile, then today's weight when it changed, then the calorie target,
 * which the backend computes from the profile, the 7-day average weight and the chosen formula (FR-03, FR-12).
 */
export function useSaveProfile() {
  const { api } = useAuth()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: async ({ profile, weighIn, formula, bodyFatPercent }: ProfileSetup) => {
      await api('/api/v1/me/profile', { method: 'PUT', body: profile })
      if (weighIn) {
        await api('/api/v1/body-weight', { method: 'POST', body: weighIn })
      }
      await api('/api/v1/nutrition/target', { method: 'PUT', body: { formula, bodyFatPercent } })
    },
    onSuccess: () => queryClient.invalidateQueries(),
  })
}

/** Changes who may see one kind of data (FR-20); the screen shows the change at once. */
export function useChangePrivacy() {
  const { api } = useAuth()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ dataType, level }: { dataType: string; level: VisibilityLevel }) =>
      api<PrivacySettings>('/api/v1/me/privacy', { method: 'PUT', body: { visibility: { [dataType]: level } } }),
    onSuccess: (settings) => queryClient.setQueryData(['privacy'], settings),
  })
}

/** The latest 50 notifications (FR-24), the newest first. */
export function useNotifications() {
  const { api } = useAuth()
  return useQuery({ queryKey: ['notifications'], queryFn: () => api<AppNotification[]>('/api/v1/notifications') })
}

/** Marks notifications as read, one request each (the backend has no "all" endpoint). */
export function useMarkRead() {
  const { api } = useAuth()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (ids: string[]) =>
      Promise.all(ids.map((id) => api(`/api/v1/notifications/${id}/read`, { method: 'PUT' }))),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['notifications'] }),
  })
}

/** The weekly or monthly report around `date` (FR-27). */
export function useReport(period: 'weekly' | 'monthly', date: string) {
  const { api } = useAuth()
  return useQuery({
    queryKey: ['report', period, date],
    queryFn: () => api<ReportSummary>(`/api/v1/reports/${period}?date=${date}`),
  })
}

/** Downloads the report as CSV (FR-28); PDF is future work. */
export function useExportCsv() {
  const { session } = useAuth()
  return useMutation({
    mutationFn: async ({ period, date }: { period: 'weekly' | 'monthly'; date: string }) =>
      saveFile(await apiDownload(`/api/v1/reports/export?format=csv&period=${period}&date=${date}`, session?.token)),
  })
}
