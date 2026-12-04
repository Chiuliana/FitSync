import { keepPreviousData, useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { orNone } from '../../shared/api/client'
import { useAuth } from '../../shared/auth/AuthContext'
import type { Food, Macros, MealType, NutritionDay, Recipe, TargetSummary } from './types'

/** What the client ate and drank on `date` (FR-11). */
export function useNutritionDay(date: string) {
  const { api } = useAuth()
  return useQuery({
    queryKey: ['nutrition-day', date],
    queryFn: () => api<NutritionDay>(`/api/v1/nutrition/days/${date}`),
    placeholderData: keepPreviousData,
  })
}

/** The calorie target's goal and formula (FR-12), or `null` before there is a target. */
export function useTargetSummary() {
  const { api } = useAuth()
  return useQuery({
    queryKey: ['nutrition-target'],
    queryFn: () => orNone(api<TargetSummary>('/api/v1/nutrition/target')),
  })
}

/** Foods whose name contains the words, at most 20 (FR-10); nothing is asked before 2 letters. */
export function useFoodSearch(query: string) {
  const { api } = useAuth()
  const words = query.trim()
  return useQuery({
    queryKey: ['foods', words],
    queryFn: () => api<Food[]>(`/api/v1/foods?query=${encodeURIComponent(words)}`),
    enabled: words.length >= 2,
    placeholderData: keepPreviousData,
  })
}

export function useRecipes() {
  const { api } = useAuth()
  return useQuery({ queryKey: ['recipes'], queryFn: () => api<Recipe[]>('/api/v1/recipes') })
}

/** One recipe, to show a sub-recipe's own ingredients. */
export function useRecipe(id: string, enabled: boolean) {
  const { api } = useAuth()
  return useQuery({ queryKey: ['recipe', id], queryFn: () => api<Recipe>(`/api/v1/recipes/${id}`), enabled })
}

export type MealEntry =
  | { kind: 'FOOD'; id: string; grams: number }
  | { kind: 'RECIPE'; id: string; grams: number }
  | { kind: 'MANUAL'; name: string; macros: Macros }

/** Everything that shows the day's food again after a change: the day, Today and the reports. */
function refreshDay(queryClient: ReturnType<typeof useQueryClient>) {
  return Promise.all([
    queryClient.invalidateQueries({ queryKey: ['nutrition-day'] }),
    queryClient.invalidateQueries({ queryKey: ['dashboard'] }),
    queryClient.invalidateQueries({ queryKey: ['report'] }),
  ])
}

/** Logs a food, a recipe or a manual entry in a meal (FR-11). */
export function useLogMeal() {
  const { api } = useAuth()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ date, mealType, entry }: { date: string; mealType: MealType; entry: MealEntry }) =>
      api('/api/v1/meals', {
        method: 'POST',
        body: {
          date,
          mealType,
          foodId: entry.kind === 'FOOD' ? entry.id : null,
          recipeId: entry.kind === 'RECIPE' ? entry.id : null,
          grams: entry.kind === 'MANUAL' ? null : entry.grams,
          manual: entry.kind === 'MANUAL' ? { name: entry.name, ...entry.macros } : null,
        },
      }),
    onSuccess: () => refreshDay(queryClient),
  })
}

/** Logs a drink of water (FR-11). */
export function useLogWater() {
  const { api } = useAuth()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ date, ml }: { date: string; ml: number }) => api('/api/v1/water', { method: 'POST', body: { date, ml } }),
    onSuccess: () => refreshDay(queryClient),
  })
}

export interface RecipeDraft {
  name: string
  items: { kind: 'FOOD' | 'RECIPE'; id: string; grams: number }[]
}

/** Saves a recipe of foods and sub-recipes (FR-10, Composite); the backend computes its macros. */
export function useCreateRecipe() {
  const { api } = useAuth()
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: ({ name, items }: RecipeDraft) => api<Recipe>('/api/v1/recipes', {
      method: 'POST',
      body: { name, items: items.map((item) => ({ foodId: item.kind === 'FOOD' ? item.id : null,
        recipeId: item.kind === 'RECIPE' ? item.id : null, grams: item.grams })) },
    }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['recipes'] }),
  })
}
