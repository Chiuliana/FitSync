import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useAuth } from '../../shared/auth/AuthContext'
import type { Challenge, Friendship, UserProgress } from './types'

/** The Social screens' server state (TanStack Query): friends, a friend's progress, and challenges. */

const FRIENDS_KEY = ['friends'] as const
const CHALLENGES_KEY = ['challenges'] as const

/** Friends and waiting requests, sent or received, the latest first (FR-19). */
export function useFriends() {
  const { api } = useAuth()
  return useQuery({ queryKey: FRIENDS_KEY, queryFn: () => api<Friendship[]>('/api/v1/friends') })
}

/** Someone the client blocked (FR-19). */
export interface BlockedUser {
  userId: string
  email: string | null
  blockedAt: string
}

/** The people the client blocked, the latest first. */
export function useBlocks() {
  const { api } = useAuth()
  return useQuery({ queryKey: ['blocks'], queryFn: () => api<BlockedUser[]>('/api/v1/blocks') })
}

/**
 * Blocks someone (`block: true`) or lifts it. Blocking ends the friendship, so friends, progress and challenges are
 * read again.
 */
export function useBlock() {
  const { api } = useAuth()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ userId, block }: { userId: string; block: boolean }) =>
      api(`/api/v1/blocks/${userId}`, { method: block ? 'PUT' : 'DELETE' }),
    onSuccess: () => queryClient.invalidateQueries(),
  })
}

/** Asks the client registered with this email to be friends. */
export function useSendFriendRequest() {
  const { api } = useAuth()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: (email: string) => api<Friendship>('/api/v1/friends', { method: 'POST', body: { email } }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: FRIENDS_KEY }),
  })
}

/** Accepts or rejects a request the client received. */
export function useAnswerFriendRequest() {
  const { api } = useAuth()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, answer }: { id: string; answer: 'ACCEPT' | 'REJECT' }) =>
      api<Friendship>(`/api/v1/friends/${id}`, { method: 'PUT', body: { answer } }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: FRIENDS_KEY }),
  })
}

/** What this user lets the viewer see (FR-20: the backend's privacy Proxy decides). */
export function useUserProgress(userId: string | undefined) {
  const { api } = useAuth()
  return useQuery({
    queryKey: ['user-progress', userId],
    queryFn: () => api<UserProgress>(`/api/v1/users/${userId}/progress`),
    enabled: userId !== undefined,
  })
}

/** The client's challenges, the latest created first (FR-22). */
export function useChallenges() {
  const { api } = useAuth()
  return useQuery({ queryKey: CHALLENGES_KEY, queryFn: () => api<Challenge[]>('/api/v1/challenges') })
}

/** Every change answers with the whole challenge, which replaces the cached copy. */
function useChallengeChange<T>(request: (input: T) => Promise<Challenge>) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: request,
    onSuccess: (challenge) =>
      queryClient.setQueryData<Challenge[]>(CHALLENGES_KEY, (challenges) => {
        if (!challenges) {
          return [challenge]
        }
        const known = challenges.some((found) => found.id === challenge.id)
        return known ? challenges.map((found) => (found.id === challenge.id ? challenge : found)) : [challenge, ...challenges]
      }),
  })
}

/** Creates a draft with the creator in it, then invites each chosen friend, one after the other. */
export function useCreateChallenge() {
  const { api } = useAuth()
  return useChallengeChange(
    async ({ workouts, days, startDate, friendIds }: { workouts: number; days: number; startDate: string;
      friendIds: string[] }) => {
      let challenge = await api<Challenge>('/api/v1/challenges', { method: 'POST', body: { workouts, days, startDate } })
      for (const friendId of friendIds) {
        challenge = await api<Challenge>(`/api/v1/challenges/${challenge.id}/invitations`, {
          method: 'POST',
          body: { friendId },
        })
      }
      return challenge
    },
  )
}

export function useInviteToChallenge(challengeId: string) {
  const { api } = useAuth()
  return useChallengeChange((friendId: string) =>
    api<Challenge>(`/api/v1/challenges/${challengeId}/invitations`, { method: 'POST', body: { friendId } }))
}

export function useJoinChallenge(challengeId: string) {
  const { api } = useAuth()
  return useChallengeChange(() => api<Challenge>(`/api/v1/challenges/${challengeId}/join`, { method: 'POST' }))
}

export function useCancelChallenge(challengeId: string) {
  const { api } = useAuth()
  return useChallengeChange(() => api<Challenge>(`/api/v1/challenges/${challengeId}/cancel`, { method: 'POST' }))
}
