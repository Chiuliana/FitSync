import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { ApiError } from '../../shared/api/client'
import { useAuth } from '../../shared/auth/AuthContext'
import { addDays } from '../../shared/dates'
import type { CoachLink } from '../coach/types'
import type {
  DailyTarget,
  Dashboard,
  NotificationItem,
  PlanAssignment,
  PrivacySettings,
  WeekReport,
  WeightHistory,
} from './types'

/**
 * The server state of Today and Body metrics (TanStack Query). Each hook is one backend answer; nothing here is
 * calculated twice: the totals come from the backend's dashboard Facade and reports.
 */

export const dashboardKey = (date: string) => ['dashboard', date] as const
export const weekKey = (date: string) => ['week', date] as const
export const weightHistoryKey = (to: string, days: number) => ['body-weight', to, days] as const

/** The day on one screen, from one call to the backend's dashboard Facade (FR-26). */
export function useDashboard(date: string) {
  const { api } = useAuth()
  return useQuery({
    queryKey: dashboardKey(date),
    queryFn: () => api<Dashboard>(`/api/v1/dashboard?date=${date}`),
  })
}

/** The week around `date`, Monday to Sunday, from the weekly report (FR-27): which days had a workout. */
export function useWeek(date: string) {
  const { api } = useAuth()
  return useQuery({
    queryKey: weekKey(date),
    queryFn: () => api<WeekReport>(`/api/v1/reports/weekly?date=${date}`),
  })
}

/**
 * Asks for something the client may not have yet; the backend's "not found" (404) then means "none", not an error.
 * Used for the plan (none until a coach assigns one) and the nutrition target (none until the client sets it).
 */
async function orNone<T>(request: Promise<T>): Promise<T | null> {
  try {
    return await request
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) {
      return null
    }
    throw error
  }
}

/** The plan the client's coach assigned (FR-17), or `null` before there is one. */
export function useMyPlan() {
  const { api } = useAuth()
  return useQuery({
    queryKey: ['my-plan'],
    queryFn: () => orNone(api<PlanAssignment>('/api/v1/me/plan')),
  })
}

/** The daily targets with the macros (FR-12, FR-13), or `null` before the client set one. */
export function useDailyTarget() {
  const { api } = useAuth()
  return useQuery({
    queryKey: ['nutrition-target'],
    queryFn: () => orNone(api<DailyTarget>('/api/v1/nutrition/target')),
  })
}

/** How many of the latest notifications are unread (FR-24). */
export function useUnreadCount() {
  const { api } = useAuth()
  return useQuery({
    queryKey: ['notifications'],
    queryFn: () => api<NotificationItem[]>('/api/v1/notifications'),
    select: (notifications) => notifications.filter((notification) => !notification.read).length,
  })
}

/** Who may see the client's data (FR-20). */
export function usePrivacy() {
  const { api } = useAuth()
  return useQuery({
    queryKey: ['privacy'],
    queryFn: () => api<PrivacySettings>('/api/v1/me/privacy'),
  })
}

/** The last `days` days of weight, ending on `to` (FR-15). */
export function useWeightHistory(to: string, days: number) {
  const { api } = useAuth()
  return useQuery({
    queryKey: weightHistoryKey(to, days),
    queryFn: () => api<WeightHistory>(`/api/v1/body-weight?from=${addDays(to, -(days - 1))}&to=${to}`),
  })
}

/** Logs (or corrects) the day's weight; the dashboard and the charts are read again afterwards (FR-14). */
export function useLogWeight() {
  const { api } = useAuth()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ date, kg }: { date: string; kg: number }) =>
      api('/api/v1/body-weight', { method: 'POST', body: { date, kg } }),
    onSuccess: () =>
      Promise.all([
        queryClient.invalidateQueries({ queryKey: ['dashboard'] }),
        queryClient.invalidateQueries({ queryKey: ['body-weight'] }),
      ]),
  })
}

/** The client's coach and coach invitations, the latest first (FR-17). */
export function useMyCoaches() {
  const { api } = useAuth()
  return useQuery({ queryKey: ['my-coaches'], queryFn: () => api<CoachLink[]>('/api/v1/me/coaches') })
}

/** Accepts or declines a coach's invitation; accepting may bring a plan, so the plan is read again too. */
export function useAnswerInvitation() {
  const { api } = useAuth()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ linkId, accept }: { linkId: string; accept: boolean }) =>
      api<CoachLink>(`/api/v1/me/coaches/${linkId}/${accept ? 'accept' : 'decline'}`, { method: 'POST' }),
    onSuccess: () =>
      Promise.all([
        queryClient.invalidateQueries({ queryKey: ['my-coaches'] }),
        queryClient.invalidateQueries({ queryKey: ['my-plan'] }),
      ]),
  })
}
