import { useMutation, useQueries, useQuery, useQueryClient } from '@tanstack/react-query'
import { ApiError } from '../../shared/api/client'
import { useAuth } from '../../shared/auth/AuthContext'
import type { Exercise, SetDraft, Suggestion, Workout } from './types'

/**
 * The training screens' server state (TanStack Query). Every change to a workout answers with the whole workout,
 * so the answer simply replaces the cached copy: the screen always shows what the backend stored.
 */

export const workoutKey = (id: string) => ['workout', id] as const
export const suggestionKey = (exerciseId: string) => ['suggestion', exerciseId] as const

export function useWorkout(id: string) {
  const { api } = useAuth()
  return useQuery({ queryKey: workoutKey(id), queryFn: () => api<Workout>(`/api/v1/workouts/${id}`) })
}

/** The catalogue changes only through migrations, so it is read once per visit. */
export function useExercises() {
  const { api } = useAuth()
  return useQuery({
    queryKey: ['exercises'],
    queryFn: () => api<Exercise[]>('/api/v1/exercises'),
    staleTime: Infinity,
  })
}

/** The suggestion for an exercise, or `null` before the client ever completed a workout with it. */
function suggestionQuery(api: ReturnType<typeof useAuth>['api'], exerciseId: string) {
  return {
    queryKey: suggestionKey(exerciseId),
    queryFn: async () => {
      try {
        return await api<Suggestion>(`/api/v1/exercises/${exerciseId}/suggestion`)
      } catch (error) {
        if (error instanceof ApiError && error.code === 'training.suggestion.not-found') {
          return null
        }
        throw error
      }
    },
  }
}

export function useSuggestion(exerciseId: string) {
  const { api } = useAuth()
  return useQuery(suggestionQuery(api, exerciseId))
}

export function useSuggestions(exerciseIds: string[]) {
  const { api } = useAuth()
  return useQueries({ queries: exerciseIds.map((exerciseId) => suggestionQuery(api, exerciseId)) })
}

export function useStartWorkout() {
  const { api } = useAuth()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: () => api<Workout>('/api/v1/workouts', { method: 'POST', body: {} }),
    onSuccess: (workout) => queryClient.setQueryData(workoutKey(workout.id), workout),
  })
}

export type WorkoutChange =
  | { kind: 'addExercise'; exerciseId: string }
  | { kind: 'addSet'; sessionExerciseId: string; draft: SetDraft }
  | { kind: 'removeSet'; setId: string }
  | { kind: 'undo' }
  | { kind: 'redo' }
  | { kind: 'complete' }

/** Sends one change of the workout; on success the cached workout is replaced by the backend's answer. */
export function useChangeWorkout(workoutId: string) {
  const { api } = useAuth()
  const queryClient = useQueryClient()
  const base = `/api/v1/workouts/${workoutId}`
  return useMutation({
    mutationFn: (change: WorkoutChange) => {
      switch (change.kind) {
        case 'addExercise':
          return api<Workout>(`${base}/exercises`, { method: 'POST', body: { exerciseId: change.exerciseId } })
        case 'addSet': {
          const { draft } = change
          return api<Workout>(`${base}/sets`, {
            method: 'POST',
            body: {
              sessionExerciseId: change.sessionExerciseId,
              weightKg: draft.weightKg,
              reps: draft.reps,
              rpe: draft.warmup ? null : draft.rpe,
              warmup: draft.warmup,
            },
          })
        }
        case 'removeSet':
          return api<Workout>(`${base}/sets/${change.setId}`, { method: 'DELETE' })
        case 'undo':
        case 'redo':
        case 'complete':
          return api<Workout>(`${base}/${change.kind}`, { method: 'POST' })
      }
    },
    onSuccess: async (workout, change) => {
      queryClient.setQueryData(workoutKey(workoutId), workout)
      if (change.kind === 'complete') {
        // Completing runs the progression engine (FR-09): the suggestions are new, today's and this week's training
        // changed, and the workout counts in the client's active challenges (FR-22).
        await Promise.all([
          queryClient.invalidateQueries({ queryKey: ['suggestion'] }),
          queryClient.invalidateQueries({ queryKey: ['dashboard'] }),
          queryClient.invalidateQueries({ queryKey: ['week'] }),
          queryClient.invalidateQueries({ queryKey: ['challenges'] }),
        ])
      }
    },
  })
}
