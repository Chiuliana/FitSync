import { useMutation, useQueries, useQuery, useQueryClient } from '@tanstack/react-query'
import { useAuth } from '../../shared/auth/AuthContext'
import type { ClientProgress, ClientSuggestion, CoachLink, Review } from './types'

/** The coach's server state (TanStack Query): clients, their progress, and the suggestions to review. */

export const COACH_LINKS_KEY = ['coach', 'clients'] as const
export const SUGGESTION_QUEUE_KEY = ['coach', 'suggestions'] as const

/** The coach's clients and invitations, the latest first. */
export function useCoachLinks() {
  const { api } = useAuth()
  return useQuery({ queryKey: COACH_LINKS_KEY, queryFn: () => api<CoachLink[]>('/api/v1/coach/clients') })
}

/** Each active client's progress, one request per client (the backend only answers for one client at a time). */
export function useClientProgress(clientIds: string[]) {
  const { api } = useAuth()
  return useQueries({
    queries: clientIds.map((clientId) => ({
      queryKey: ['coach', 'progress', clientId],
      queryFn: () => api<ClientProgress>(`/api/v1/coach/clients/${clientId}/progress`),
    })),
  })
}

/** Invites the client registered with this email (decision of week 5: invite, then the client accepts). */
export function useInviteClient() {
  const { api } = useAuth()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (email: string) => api<CoachLink>('/api/v1/coach/clients', { method: 'POST', body: { email } }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: COACH_LINKS_KEY }),
  })
}

/** Ends the coaching, from either side (FR-17): the coach's lists and the client's coach are read again. */
export function useEndCoaching() {
  const { api } = useAuth()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (linkId: string) => api<CoachLink>(`/api/v1/coach-links/${linkId}/end`, { method: 'POST' }),
    onSuccess: () =>
      Promise.all([
        queryClient.invalidateQueries({ queryKey: COACH_LINKS_KEY }),
        queryClient.invalidateQueries({ queryKey: SUGGESTION_QUEUE_KEY }),
        queryClient.invalidateQueries({ queryKey: ['my-coaches'] }),
      ]),
  })
}

/** What waits for the coach's review, the oldest first (FR-18). */
export function useSuggestionQueue() {
  const { api } = useAuth()
  return useQuery({
    queryKey: SUGGESTION_QUEUE_KEY,
    queryFn: () => api<ClientSuggestion[]>('/api/v1/coach/suggestions'),
  })
}

/**
 * Approves, modifies or blocks one suggestion (FR-18). The reviewed suggestion takes its place in the cached queue,
 * so the row shows the decision; the backend allows one review, so there is no undo.
 */
export function useReviewSuggestion() {
  const { api } = useAuth()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ suggestion, review }: { suggestion: ClientSuggestion; review: Review }) =>
      api<ClientSuggestion>(`/api/v1/clients/${suggestion.clientId}/suggestions/${suggestion.id}`, {
        method: 'PUT',
        body: review,
      }),
    onSuccess: (reviewed) => {
      queryClient.setQueryData<ClientSuggestion[]>(SUGGESTION_QUEUE_KEY, (queue) =>
        queue?.map((suggestion) => (suggestion.id === reviewed.id ? reviewed : suggestion)))
      return queryClient.invalidateQueries({ queryKey: ['coach', 'progress', reviewed.clientId] })
    },
  })
}
