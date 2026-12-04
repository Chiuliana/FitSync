/** The nutrition API's shapes, as the backend sends them (Nutrition module). */

export type MealType = 'BREAKFAST' | 'LUNCH' | 'DINNER' | 'SNACK'
export const MEAL_TYPES: MealType[] = ['BREAKFAST', 'LUNCH', 'DINNER', 'SNACK']
export const MEAL_LABELS: Record<MealType, string> = { BREAKFAST: 'Breakfast', LUNCH: 'Lunch', DINNER: 'Dinner', SNACK: 'Snack' }

export interface Macros {
  kcal: number
  proteinG: number
  carbsG: number
  fatG: number
}

/** `GET /api/v1/foods?query=` (FR-10): a catalogue food, values per 100 g. */
export interface Food extends Macros {
  id: string
  name: string
}

/** One entry of a day (FR-11): a food, a recipe or a manual entry, with the macros of the amount eaten. */
export interface Meal {
  id: string
  mealType: MealType
  source: 'FOOD' | 'RECIPE' | 'MANUAL'
  foodId: string | null
  recipeId: string | null
  name: string
  grams: number | null
  macros: Macros
}

/** `GET /api/v1/nutrition/days/{date}`: what the client ate and drank, with the target when there is one. */
export interface NutritionDay {
  date: string
  total: Macros
  meals: Meal[]
  waterMl: number
  target: { kcal: number; proteinG: number; carbsG: number; fatG: number; waterMl: number; remainingKcal: number;
    remainingWaterMl: number } | null
}

/** `GET /api/v1/recipes` (FR-10, the Composite pattern): a recipe of foods and other recipes. */
export interface Recipe {
  id: string
  name: string
  weightG: number
  total: Macros
  per100g: Macros
  items: { kind: 'FOOD' | 'RECIPE'; foodId: string | null; recipeId: string | null; name: string; grams: number;
    macros: Macros }[]
}

/** The parts of `GET /api/v1/nutrition/target` the Nutrition card shows. */
export interface TargetSummary {
  goal: 'CUT' | 'BULK' | 'MAINTAIN'
  formula: 'MIFFLIN_ST_JEOR' | 'HARRIS_BENEDICT' | 'KATCH_MCARDLE'
  kcal: number
}

/** What can be added to a meal: a catalogue food or one of the client's recipes, both per 100 g. */
export type Pick =
  | { kind: 'FOOD'; id: string; name: string; per100g: Macros }
  | { kind: 'RECIPE'; id: string; name: string; per100g: Macros }
