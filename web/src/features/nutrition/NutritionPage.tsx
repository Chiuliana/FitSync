import { Link, useSearchParams } from 'react-router'
import { ClientLayout } from '../../app/ClientLayout'
import { addDays, localToday, shortDay } from '../../shared/dates'
import { DropIcon } from '../../shared/ui/icons'
import { useLogWater, useNutritionDay, useTargetSummary } from './api'
import { trim } from './macros'
import { MEAL_LABELS, MEAL_TYPES, type Meal, type MealType, type NutritionDay } from './types'

const GOALS = { CUT: 'Cut', BULK: 'Bulk', MAINTAIN: 'Maintain' } as const
const FORMULAS = { MIFFLIN_ST_JEOR: 'Mifflin–St Jeor', HARRIS_BENEDICT: 'Harris–Benedict', KATCH_MCARDLE: 'Katch–McArdle' } as const
const BARS = 10
const GLASS_ML = 250

/**
 * Nutrition (ui-design canvas: Nutrition; FR-11, FR-12, FR-13): the day's calories against the target with the
 * macros, water with one tap, and the four meals with what is in them. Any earlier day can be opened; days ahead
 * cannot. The day is in the address (`?date=`), so adding food comes back to it.
 */
export function NutritionPage() {
  const today = localToday()
  const [params, setParams] = useSearchParams()
  const date = params.get('date') && params.get('date')! <= today ? params.get('date')! : today
  const day = useNutritionDay(date)
  const target = useTargetSummary()
  const water = useLogWater()
  const go = (next: string) => setParams(next === today ? {} : { date: next })

  return (
    <ClientLayout>
      <header className="flex items-center justify-between">
        <h1 className="font-display text-[30px] font-bold tracking-[-0.02em]">Nutrition</h1>
        <div className="flex h-10 items-center gap-1 rounded-full bg-surface px-1.5 text-[13px]">
          <button type="button" aria-label="Previous day" onClick={() => go(addDays(date, -1))} className="w-7 text-muted">‹</button>
          <span className="font-semibold">{date === today ? 'Today' : shortDay(date)}</span>
          <button type="button" aria-label="Next day" disabled={date >= today} onClick={() => go(addDays(date, 1))}
            className="w-7 text-muted disabled:opacity-30">›</button>
        </div>
      </header>

      {day.isPending && <p className="text-muted">Loading…</p>}
      {day.isError && <p role="alert" className="text-danger">{day.error.message}</p>}
      {day.data && (
        <>
          <Summary day={day.data} label={target.data ? `${GOALS[target.data.goal]} · ${FORMULAS[target.data.formula]}` : null} />
          <section aria-label="Water" className="flex items-center gap-3 rounded-3xl bg-surface px-3.5 py-3">
            <span aria-hidden="true" className="flex size-10 items-center justify-center rounded-full bg-lime/14 text-lime"><DropIcon size={18} /></span>
            <span className="flex flex-1 flex-col gap-1.5">
              <span className="text-sm">
                <b>{litres(day.data.waterMl)} L</b>
                {day.data.target && <span className="text-muted"> / {litres(day.data.target.waterMl)} L water</span>}
              </span>
              {day.data.target && (
                <span className="block h-1.5 rounded-sm bg-line">
                  <span className="block h-1.5 rounded-sm bg-lime"
                    style={{ width: `${Math.min(100, Math.round((day.data.waterMl / day.data.target.waterMl) * 100))}%` }} />
                </span>
              )}
            </span>
            <button type="button" disabled={water.isPending} onClick={() => water.mutate({ date, ml: GLASS_ML })}
              className="h-10 rounded-full bg-lime px-3.5 text-[13px] font-semibold text-ground disabled:opacity-60">
              +{GLASS_ML} ml
            </button>
          </section>
          {water.error && <p role="alert" className="text-sm text-danger">{water.error.message}</p>}

          <div className="flex flex-col gap-2">
            {MEAL_TYPES.map((type) => (
              <MealRow key={type} type={type} date={date} meals={day.data.meals.filter((meal) => meal.mealType === type)} />
            ))}
          </div>
        </>
      )}
    </ClientLayout>
  )
}

function Summary({ day, label }: { day: NutritionDay; label: string | null }) {
  const eaten = Math.round(day.total.kcal)
  const target = day.target
  if (!target) {
    return (
      <section aria-label="Calories" className="flex flex-col gap-2 rounded-[28px] bg-surface p-[18px]">
        <span className="font-display text-[40px] leading-none font-extrabold">{eaten.toLocaleString('en-US')}</span>
        <span className="text-[13px] text-muted">kcal eaten</span>
        <Link to="/onboarding" className="text-sm font-semibold text-lime">Set your calorie target ›</Link>
      </section>
    )
  }
  const filled = Math.min(BARS, Math.round((eaten / target.kcal) * BARS))
  const left = target.kcal - eaten
  return (
    <section aria-label="Calories" className="flex flex-col gap-3.5 rounded-[28px] bg-lime p-[18px] text-ground">
      <div className="flex justify-between text-xs font-semibold">
        <span>{label ?? 'Daily target'}</span>
        <span>Target {target.kcal.toLocaleString('en-US')} kcal</span>
      </div>
      <div className="flex items-end justify-between">
        <div className="flex flex-col">
          <span className="font-display text-5xl leading-[0.95] font-extrabold tracking-[-0.03em]">{eaten.toLocaleString('en-US')}</span>
          <span className="text-[13px] font-medium">
            kcal eaten · {left >= 0 ? `${left.toLocaleString('en-US')} left` : `${(-left).toLocaleString('en-US')} over`}
          </span>
        </div>
        <span aria-hidden="true" className="flex h-11 w-[120px] gap-[3px]">
          {Array.from({ length: BARS }, (_, index) => (
            <span key={index} className={`flex-1 rounded-[2px] ${index < filled ? 'bg-ground' : 'bg-ground/25'}`} />
          ))}
        </span>
      </div>
      <div className="grid grid-cols-3 gap-2">
        <Macro label="Protein" eaten={day.total.proteinG} target={target.proteinG} />
        <Macro label="Carbs" eaten={day.total.carbsG} target={target.carbsG} />
        <Macro label="Fat" eaten={day.total.fatG} target={target.fatG} />
      </div>
      <Link to="/onboarding" className="self-start text-xs font-semibold underline">Change goal or formula</Link>
    </section>
  )
}

function Macro({ label, eaten, target }: { label: string; eaten: number; target: number }) {
  return (
    <div className="flex flex-col gap-0.5 rounded-2xl bg-ground/10 p-2.5">
      <span className="text-[11px] font-semibold">{label}</span>
      <b className="text-[15px]">{Math.round(eaten)}<span className="text-[11px] font-medium"> / {target} g</span></b>
    </div>
  )
}

/** One meal: what is in it and its calories, and the way to add to it. */
function MealRow({ type, date, meals }: { type: MealType; date: string; meals: Meal[] }) {
  const add = `/nutrition/add?meal=${type}&date=${date}`
  if (meals.length === 0) {
    return (
      <Link to={add} aria-label={`Add to ${MEAL_LABELS[type].toLowerCase()}`}
        className="flex items-center gap-3 rounded-[22px] border-[1.5px] border-dashed border-[#3a3b40] px-3.5 py-3 text-chalk">
        <span className="flex flex-1 flex-col gap-0.5">
          <b className="text-[15px]">{MEAL_LABELS[type]}</b>
          <span className="text-xs text-muted">Nothing logged yet</span>
        </span>
        <span aria-hidden="true" className="flex size-9 items-center justify-center rounded-full bg-lime text-xl text-ground">+</span>
      </Link>
    )
  }
  const kcal = Math.round(meals.reduce((sum, meal) => sum + meal.macros.kcal, 0))
  return (
    <section aria-label={MEAL_LABELS[type]} className="flex flex-col gap-2 rounded-[22px] bg-surface px-3.5 py-3">
      <div className="flex items-center gap-3">
        <span className="flex flex-1 flex-col gap-0.5">
          <b className="text-[15px]">{MEAL_LABELS[type]}</b>
          <span className="text-xs text-muted">{meals.length} {meals.length === 1 ? 'item' : 'items'}</span>
        </span>
        <span className="text-sm font-semibold">{kcal.toLocaleString('en-US')} kcal</span>
        <Link to={add} aria-label={`Add to ${MEAL_LABELS[type].toLowerCase()}`}
          className="flex size-9 items-center justify-center rounded-full bg-line text-xl">+</Link>
      </div>
      <ul className="flex flex-col gap-1 border-t border-line pt-2">
        {meals.map((meal) => (
          <li key={meal.id} className="flex gap-2 text-[13px]">
            <span className="flex-1 text-[#d4d4ce]">{meal.name}{meal.source === 'RECIPE' && <span className="text-lime"> · recipe</span>}</span>
            <span className="text-muted">{meal.grams !== null ? `${trim(meal.grams)} g` : 'manual'}</span>
            <span className="w-16 text-right text-muted">{Math.round(meal.macros.kcal)} kcal</span>
          </li>
        ))}
      </ul>
    </section>
  )
}

/** 1500 → "1.5", 1250 → "1.25" */
function litres(ml: number): string {
  return String(Math.round(ml / 10) / 100)
}
