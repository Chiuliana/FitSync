import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useAuth } from '../../shared/auth/AuthContext'
import type { Exercise } from '../training/types'
import type { Food } from '../nutrition/types'

/** The administration screens' server state (FR-29). */

export type AdminRole = 'CLIENT' | 'COACH' | 'ADMIN'
export type AccountStatus = 'ACTIVE' | 'SUSPENDED'

export interface AdminUser {
  id: string
  email: string
  role: AdminRole
  status: AccountStatus
  registeredAt: string
}

export function useAdminUsers() {
  const { api } = useAuth()
  return useQuery({ queryKey: ['admin-users'], queryFn: () => api<AdminUser[]>('/api/v1/admin/users') })
}

/** Changes another account's role or status; the administrator's own account is refused by the backend. */
export function useChangeUser() {
  const { api } = useAuth()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, ...change }: { id: string; role?: AdminRole; status?: AccountStatus }) =>
      api<AdminUser>(`/api/v1/admin/users/${id}`, { method: 'PATCH', body: change }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['admin-users'] }),
  })
}

export type ExerciseDraft = Omit<Exercise, 'id'> & { id?: string }

/** Adds an exercise (no id) or changes one. */
export function useSaveExercise() {
  const { api } = useAuth()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, ...exercise }: ExerciseDraft) =>
      api<Exercise>(id ? `/api/v1/admin/exercises/${id}` : '/api/v1/admin/exercises',
        { method: id ? 'PUT' : 'POST', body: exercise }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['exercises'] }),
  })
}

export type FoodDraft = Omit<Food, 'id'> & { id?: string }

/** Adds a food (no id) or corrects one; values per 100 g. */
export function useSaveFood() {
  const { api } = useAuth()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ id, ...food }: FoodDraft) =>
      api<Food>(id ? `/api/v1/admin/foods/${id}` : '/api/v1/admin/foods', { method: id ? 'PUT' : 'POST', body: food }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['foods'] }),
  })
}
