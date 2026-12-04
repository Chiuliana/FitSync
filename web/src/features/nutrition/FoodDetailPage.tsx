import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router'
import { BackIcon, CameraIcon } from '../../shared/ui/icons'
import { useLogMeal } from './api'
import { FoodIllustration } from './FoodIllustration'
import { useMealTarget } from './FoodSearchPage'
import { PortionPicker } from './PortionPicker'
import { MEAL_LABELS, MEAL_TYPES, type MealType, type Pick } from './types'

/**
 * Food detail (ui-design canvas: FoodDetail; FR-10, FR-11): the default illustration, the values per 100 g, the
 * portion and the meal to add it to. The backend has no "one food" endpoint, so the food comes from the search it was
 * opened from; opened on its own, the page goes back to the search. Food photos are future work (Media).
 */
export function FoodDetailPage() {
  const { meal: initialMeal, date, back } = useMealTarget()
  const pick = (useLocation().state as { pick?: Pick } | null)?.pick
  const navigate = useNavigate()
  const log = useLogMeal()
  const [grams, setGrams] = useState(100)
  const [meal, setMeal] = useState<MealType>(initialMeal)

  if (!pick) {
    return <Navigate to={`/nutrition/add?meal=${initialMeal}&date=${date}`} replace />
  }
  return (
    <main className="mx-auto flex min-h-dvh max-w-[390px] flex-col gap-3.5 px-4 pt-6 pb-6">
      <div className="relative flex h-[250px] items-center justify-center rounded-[32px] bg-[radial-gradient(80%_80%_at_50%_90%,#2a4a0e_0%,#17181b_72%)]">
        <FoodIllustration recipe={pick.kind === 'RECIPE'} className="h-[180px] w-[240px]" />
        <Link to={`/nutrition/add?meal=${initialMeal}&date=${date}`} aria-label="Back to the search"
          className="absolute top-3.5 left-3.5 flex size-11 items-center justify-center rounded-full bg-ground/60 text-chalk">
          <BackIcon size={18} />
        </Link>
        <span className="absolute top-3.5 right-3.5 inline-flex h-10 items-center gap-1.5 rounded-full bg-ground/60 px-3.5 text-xs text-muted">
          <CameraIcon size={14} />Photos later
        </span>
        <span className="absolute bottom-3.5 left-3.5 inline-flex h-[26px] items-center rounded-full bg-ground/60 px-2.5 text-[11px] text-[#d4d4ce]">
          Default illustration
        </span>
      </div>

      <div className="flex items-end justify-between gap-3">
        <div className="flex flex-col gap-1">
          <span className="text-xs text-muted">{pick.kind === 'RECIPE' ? 'My recipe' : 'Food catalogue'}</span>
          <h1 className="font-display text-[28px] leading-tight font-bold tracking-[-0.02em]">{pick.name}</h1>
        </div>
        <span className="shrink-0 text-[13px] text-muted">{Math.round(pick.per100g.kcal)} kcal / 100 g</span>
      </div>

      <PortionPicker per100g={pick.per100g} grams={grams} onGrams={setGrams} large />

      <div role="group" aria-label="Meal" className="flex gap-1.5">
        {MEAL_TYPES.map((type) => (
          <button key={type} type="button" aria-pressed={meal === type} onClick={() => setMeal(type)}
            className={`h-[38px] flex-1 rounded-full text-[13px] ${meal === type ? 'bg-chalk font-semibold text-ground' : 'bg-surface text-muted'}`}>
            {MEAL_LABELS[type]}
          </button>
        ))}
      </div>

      {log.error && <p role="alert" className="text-sm text-danger">{log.error.message}</p>}
      <button type="button" disabled={log.isPending}
        onClick={() => log.mutate({ date, mealType: meal, entry: { kind: pick.kind, id: pick.id, grams } }, { onSuccess: () => navigate(back) })}
        className="mt-auto h-[58px] rounded-full bg-lime text-base font-bold text-ground disabled:opacity-60">
        Add {grams} g to {MEAL_LABELS[meal].toLowerCase()}
      </button>
    </main>
  )
}
