import { useState, type FormEvent } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { localToday } from '../../shared/dates'
import { BackIcon, SearchIcon } from '../../shared/ui/icons'
import { useFoodSearch, useLogMeal, useRecipes, type MealEntry } from './api'
import { FoodIllustration } from './FoodIllustration'
import { macroLine } from './macros'
import { PortionPicker } from './PortionPicker'
import { MEAL_LABELS, MEAL_TYPES, type MealType, type Pick } from './types'

type Tab = 'ALL' | 'RECIPES' | 'MANUAL'
const TABS: { tab: Tab; label: string }[] = [
  { tab: 'ALL', label: 'All' }, { tab: 'RECIPES', label: 'My recipes' }, { tab: 'MANUAL', label: 'Manual' },
]

/** The meal and day an add screen works on, from the address; an unknown meal is a snack, a missing day today. */
export function useMealTarget(): { meal: MealType; date: string; back: string; query: string } {
  const [params] = useSearchParams()
  const raw = params.get('meal') as MealType | null
  const meal = raw && MEAL_TYPES.includes(raw) ? raw : 'SNACK'
  const date = params.get('date') ?? localToday()
  return { meal, date, back: date === localToday() ? '/nutrition' : `/nutrition?date=${date}`, query: `meal=${meal}&date=${date}` }
}

/**
 * Add food (ui-design canvas: FoodSearch; FR-10, FR-11): search the catalogue and the client's recipes, pick one,
 * choose the grams and add it to the meal. A food can also be typed in by hand with its macros. The design's barcode
 * scanner, "Recent" and Open Food Facts results have no backend; food photos are future work (Media).
 */
export function FoodSearchPage() {
  const { meal, date, back, query } = useMealTarget()
  const navigate = useNavigate()
  const [tab, setTab] = useState<Tab>('ALL')
  const [words, setWords] = useState('')
  const [picked, setPicked] = useState<Pick | null>(null)
  const [grams, setGrams] = useState(100)
  const foods = useFoodSearch(words)
  const recipes = useRecipes()
  const log = useLogMeal()
  const lower = words.trim().toLowerCase()
  const myRecipes = (recipes.data ?? []).filter((recipe) => recipe.name.toLowerCase().includes(lower))
  const picks: Pick[] = [
    ...(tab === 'ALL' && lower.length >= 2 ? (foods.data ?? []).map((food): Pick =>
      ({ kind: 'FOOD', id: food.id, name: food.name, per100g: food })) : []),
    ...((tab === 'RECIPES' || (tab === 'ALL' && lower.length >= 2)) ? myRecipes.map((recipe): Pick =>
      ({ kind: 'RECIPE', id: recipe.id, name: recipe.name, per100g: recipe.per100g })) : []),
  ]

  const addEntry = (entry: MealEntry) =>
    log.mutate({ date, mealType: meal, entry }, { onSuccess: () => navigate(back) })

  return (
    <main className="relative mx-auto flex min-h-dvh max-w-[390px] flex-col gap-3.5 px-4 pt-6 pb-[380px]">
      <header className="flex items-center gap-3">
        <Link to={back} aria-label="Back to nutrition" className="flex size-11 items-center justify-center rounded-full bg-surface text-chalk">
          <BackIcon size={18} />
        </Link>
        <h1 className="font-display flex-1 text-2xl font-bold">Add to {MEAL_LABELS[meal].toLowerCase()}</h1>
        <Link to={`/nutrition/recipes/new?${query}`} className="inline-flex h-9 items-center rounded-full bg-surface px-3.5 text-[13px]">
          New recipe
        </Link>
      </header>

      {tab !== 'MANUAL' && (
        <label className="flex h-14 items-center gap-2.5 rounded-full border border-line bg-surface px-[18px] focus-within:border-lime">
          <span className="text-lime"><SearchIcon size={18} /></span>
          <input type="search" autoFocus value={words} onChange={(event) => setWords(event.target.value)}
            placeholder={tab === 'RECIPES' ? 'Search my recipes' : 'Search foods'} aria-label="Search foods"
            className="min-w-0 flex-1 bg-transparent text-base text-chalk outline-none placeholder:text-[#8a8a83]" />
        </label>
      )}
      <div role="group" aria-label="Show" className="flex gap-2">
        {TABS.map((option) => (
          <button key={option.tab} type="button" aria-pressed={tab === option.tab}
            onClick={() => { setTab(option.tab); setPicked(null) }}
            className={`h-[34px] rounded-full px-3.5 text-[13px] ${tab === option.tab ? 'bg-chalk font-semibold text-ground' : 'bg-surface'}`}>
            {option.label}
          </button>
        ))}
      </div>

      {log.error && <p role="alert" className="text-sm text-danger">{log.error.message}</p>}
      {tab === 'MANUAL' ? (
        <ManualEntry saving={log.isPending} onSave={(name, macros) => addEntry({ kind: 'MANUAL', name, macros })} />
      ) : (
        <>
          {tab === 'ALL' && lower.length < 2 && <p className="text-sm text-muted">Type at least 2 letters to search.</p>}
          {foods.isError && <p role="alert" className="text-sm text-danger">{foods.error.message}</p>}
          {tab === 'RECIPES' && recipes.data?.length === 0 && (
            <p className="text-sm text-muted">No recipes yet. Make one with “New recipe”.</p>
          )}
          {lower.length >= 2 && foods.data && picks.length === 0 && <p className="text-sm text-muted">Nothing matches “{words.trim()}”.</p>}
          <ul className="flex flex-col gap-2">
            {picks.map((pick) => (
              <li key={`${pick.kind}-${pick.id}`}>
                <button type="button" aria-pressed={picked?.id === pick.id} onClick={() => { setPicked(pick); setGrams(100) }}
                  className={`flex w-full items-center gap-3 rounded-[22px] border-[1.5px] bg-surface py-2.5 pr-3.5 pl-2.5 text-left text-chalk ${
                    picked?.id === pick.id ? 'border-lime' : 'border-transparent'}`}>
                  <span className="flex size-12 flex-none items-center justify-center rounded-2xl bg-[#22301a]">
                    <FoodIllustration recipe={pick.kind === 'RECIPE'} className="h-[33px] w-11" />
                  </span>
                  <span className="flex min-w-0 flex-1 flex-col gap-[3px]">
                    <b className="text-[15px]">{pick.name}</b>
                    <span className="text-xs text-muted">{macroLine(pick.per100g)} per 100 g</span>
                  </span>
                  <span className={`inline-flex h-6 items-center rounded-full px-2 text-[11px] ${
                    pick.kind === 'RECIPE' ? 'bg-lime/14 text-lime' : 'bg-line'}`}>
                    {pick.kind === 'RECIPE' ? 'Recipe' : 'Catalogue'}
                  </span>
                </button>
              </li>
            ))}
          </ul>
        </>
      )}

      {picked && tab !== 'MANUAL' && (
        <section aria-label="Portion" className="fixed inset-x-0 bottom-0 mx-auto flex max-w-[390px] flex-col gap-3.5 rounded-t-[32px] border-t border-line bg-surface px-4 pt-3 pb-6">
          <span aria-hidden="true" className="h-1 w-10 self-center rounded-sm bg-[#3a3b40]" />
          <div className="flex items-center gap-3">
            <b className="flex-1 text-[17px]">{picked.name}</b>
            <Link to={`/nutrition/item?${query}`} state={{ pick: picked }} className="text-[13px] text-lime">Details ›</Link>
          </div>
          <PortionPicker per100g={picked.per100g} grams={grams} onGrams={setGrams} />
          <button type="button" disabled={log.isPending} onClick={() => addEntry({ kind: picked.kind, id: picked.id, grams })}
            className="h-14 rounded-full bg-lime text-base font-semibold text-ground disabled:opacity-60">
            Add {grams} g
          </button>
        </section>
      )}
    </main>
  )
}

/** A food that is not in the catalogue: its name and the macros of the whole amount eaten. */
function ManualEntry({ saving, onSave }: { saving: boolean; onSave: (name: string, macros: { kcal: number;
  proteinG: number; carbsG: number; fatG: number }) => void }) {
  const [name, setName] = useState('')
  const [values, setValues] = useState({ kcal: '', proteinG: '', carbsG: '', fatG: '' })
  const fields: { key: keyof typeof values; label: string }[] = [
    { key: 'kcal', label: 'Calories (kcal)' }, { key: 'proteinG', label: 'Protein (g)' },
    { key: 'carbsG', label: 'Carbs (g)' }, { key: 'fatG', label: 'Fat (g)' },
  ]
  function submit(event: FormEvent) {
    event.preventDefault()
    onSave(name.trim(), { kcal: Number(values.kcal), proteinG: Number(values.proteinG || 0),
      carbsG: Number(values.carbsG || 0), fatG: Number(values.fatG || 0) })
  }
  return (
    <form onSubmit={submit} className="flex flex-col gap-3 rounded-3xl bg-surface p-4">
      <p className="text-xs text-muted">For food that is not in the catalogue: the macros of the whole amount you ate.</p>
      <label className="flex flex-col gap-1.5 text-xs text-muted">
        Name
        <input value={name} onChange={(event) => setName(event.target.value)} required maxLength={150}
          className="h-12 rounded-full border border-line bg-ground px-4 text-base text-chalk outline-none focus:border-lime" />
      </label>
      <div className="grid grid-cols-2 gap-2">
        {fields.map((field) => (
          <label key={field.key} className="flex flex-col gap-1.5 text-xs text-muted">
            {field.label}
            <input type="number" inputMode="decimal" min="0" step="0.1" value={values[field.key]} required={field.key === 'kcal'}
              onChange={(event) => setValues((now) => ({ ...now, [field.key]: event.target.value }))}
              className="h-12 rounded-full border border-line bg-ground px-4 text-base text-chalk outline-none focus:border-lime" />
          </label>
        ))}
      </div>
      <button type="submit" disabled={saving || !name.trim() || values.kcal === ''}
        className="h-14 rounded-full bg-lime text-base font-semibold text-ground disabled:opacity-60">
        Add
      </button>
    </form>
  )
}
