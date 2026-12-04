import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { BackIcon, ChevronDownIcon } from '../../shared/ui/icons'
import { useCreateRecipe, useFoodSearch, useRecipe, useRecipes } from './api'
import { useMealTarget } from './FoodSearchPage'
import { add, macroLine, portion, stepGrams, trim } from './macros'
import type { Macros } from './types'

interface Ingredient {
  kind: 'FOOD' | 'RECIPE'
  id: string
  name: string
  grams: number
  per100g: Macros
}

/**
 * Recipe builder (ui-design canvas: RecipeBuilder; FR-10, the Composite pattern on the backend): a name and
 * ingredients that are foods or other recipes, each with its grams; the totals add up as it is built, and a
 * sub-recipe opens to show its own ingredients. The backend has no portions, so the totals are for the whole recipe;
 * logging it takes the grams eaten. Saving goes back to adding food, where the recipe is in "My recipes".
 */
export function RecipeBuilderPage() {
  const { query } = useMealTarget()
  const navigate = useNavigate()
  const create = useCreateRecipe()
  const [name, setName] = useState('')
  const [items, setItems] = useState<Ingredient[]>([])
  const [adding, setAdding] = useState<'FOOD' | 'RECIPE' | null>(null)
  const totals = add(...items.map((item) => portion(item.per100g, item.grams)))
  const weight = items.reduce((sum, item) => sum + item.grams, 0)
  const backTo = `/nutrition/add?${query}`

  const append = (item: Omit<Ingredient, 'grams'>) => {
    setItems((now) => [...now, { ...item, grams: 100 }])
    setAdding(null)
  }
  const setGrams = (index: number, grams: number) =>
    setItems((now) => now.map((item, position) => (position === index ? { ...item, grams } : item)))

  return (
    <main className="mx-auto flex min-h-dvh max-w-[390px] flex-col gap-3.5 px-4 pt-6 pb-6">
      <div className="flex items-center justify-between">
        <Link to={backTo} aria-label="Back to adding food" className="flex size-11 items-center justify-center rounded-full bg-surface text-chalk">
          <BackIcon size={18} />
        </Link>
        <span className="text-[13px] text-muted">New recipe</span>
        <span className="size-11" />
      </div>
      <div className="flex flex-col gap-1">
        <label>
          <span className="sr-only">Recipe name</span>
          <input value={name} onChange={(event) => setName(event.target.value)} placeholder="Recipe name" maxLength={100}
            className="font-display w-full bg-transparent text-[28px] font-bold tracking-[-0.02em] text-chalk outline-none placeholder:text-[#55565b]" />
        </label>
        <span className="text-[13px] text-muted">{items.length} {items.length === 1 ? 'ingredient' : 'ingredients'} · {weight} g total</span>
      </div>

      <section aria-label="Totals" className="grid grid-cols-4 gap-1.5 rounded-3xl bg-lime p-3.5 text-ground">
        <Total value={String(totals.kcal)} label="kcal" />
        <Total value={trim(totals.proteinG)} label="protein g" />
        <Total value={trim(totals.carbsG)} label="carbs g" />
        <Total value={trim(totals.fatG)} label="fat g" />
      </section>

      <div className="flex items-baseline justify-between">
        <h2 className="text-base font-semibold">Ingredients</h2>
        <span className="text-xs text-muted">Macros calculated automatically</span>
      </div>
      <ul className="flex flex-col gap-1.5">
        {items.map((item, index) => (
          <IngredientRow key={`${item.id}-${index}`} item={item}
            onGrams={(grams) => setGrams(index, grams)}
            onRemove={() => setItems((now) => now.filter((_, position) => position !== index))} />
        ))}
      </ul>

      {adding === 'FOOD' && <FoodPicker onPick={append} onClose={() => setAdding(null)} />}
      {adding === 'RECIPE' && <RecipePicker onPick={append} onClose={() => setAdding(null)} />}
      {adding === null && (
        <div className="flex gap-2">
          <button type="button" onClick={() => setAdding('FOOD')}
            className="h-12 flex-1 rounded-full border-[1.5px] border-dashed border-[#3a3b40] text-sm">+ Food</button>
          <button type="button" onClick={() => setAdding('RECIPE')}
            className="h-12 flex-1 rounded-full border-[1.5px] border-dashed border-[#3a3b40] text-sm">+ Sub-recipe</button>
        </div>
      )}

      {create.error && <p role="alert" className="text-sm text-danger">{create.error.message}</p>}
      <button type="button" disabled={create.isPending || !name.trim() || items.length === 0}
        onClick={() => create.mutate({ name: name.trim(), items }, { onSuccess: () => navigate(backTo) })}
        className="mt-auto h-14 rounded-full bg-lime text-base font-semibold text-ground disabled:opacity-60">
        Save recipe
      </button>
    </main>
  )
}

function Total({ value, label }: { value: string; label: string }) {
  return (
    <span className="flex flex-col gap-0.5">
      <b className="font-display text-[22px]">{value}</b>
      <span className="text-[11px] font-semibold">{label}</span>
    </span>
  )
}

function IngredientRow({ item, onGrams, onRemove }: { item: Ingredient; onGrams: (grams: number) => void; onRemove: () => void }) {
  const [open, setOpen] = useState(false)
  const sub = useRecipe(item.id, item.kind === 'RECIPE' && open)
  const kcal = portion(item.per100g, item.grams).kcal
  return (
    <li aria-label={item.name} className={`flex flex-col gap-1.5 rounded-[20px] px-3.5 py-2.5 ${
      item.kind === 'RECIPE' ? 'border border-lime/35 bg-surface-2' : 'bg-surface'}`}>
      <div className="flex items-center gap-2.5">
        {item.kind === 'RECIPE' ? (
          <button type="button" aria-expanded={open} aria-label={`Ingredients of ${item.name}`} onClick={() => setOpen((now) => !now)}
            className={`flex size-7 items-center justify-center rounded-full bg-lime text-ground ${open ? '' : '-rotate-90'}`}>
            <ChevronDownIcon size={14} />
          </button>
        ) : (
          <span aria-hidden="true" className="size-2 rounded-full bg-chalk" />
        )}
        <span className="flex min-w-0 flex-1 flex-col">
          <b className="truncate text-sm font-medium">{item.name}</b>
          {item.kind === 'RECIPE' && <span className="text-[11px] text-lime">Sub-recipe</span>}
        </span>
        <span className="text-[13px] font-semibold">{kcal} kcal</span>
        <button type="button" aria-label={`Remove ${item.name}`} onClick={onRemove}
          className="flex size-7 items-center justify-center rounded-full bg-line text-xs text-muted">✕</button>
      </div>
      <div className="flex items-center gap-2 pl-[38px]">
        <button type="button" aria-label={`Less ${item.name}`} onClick={() => onGrams(stepGrams(item.grams, -1))}
          className="size-8 rounded-full bg-line">−</button>
        <output aria-label={`Grams of ${item.name}`} className="w-16 text-center text-[13px]">{item.grams} g</output>
        <button type="button" aria-label={`More ${item.name}`} onClick={() => onGrams(stepGrams(item.grams, 1))}
          className="size-8 rounded-full bg-line">+</button>
      </div>
      {open && sub.data && (
        <ul className="ml-[13px] flex flex-col gap-1 border-l-2 border-line pl-5">
          {sub.data.items.map((part) => (
            <li key={`${part.name}-${part.grams}`} className="flex gap-2.5 py-1 text-[13px]">
              <span className="flex-1 text-[#d4d4ce]">{part.name}</span>
              <span className="text-muted">{trim(part.grams)} g</span>
              <span className="w-14 text-right text-muted">{Math.round(part.macros.kcal)} kcal</span>
            </li>
          ))}
        </ul>
      )}
    </li>
  )
}

function FoodPicker({ onPick, onClose }: { onPick: (item: Omit<Ingredient, 'grams'>) => void; onClose: () => void }) {
  const [words, setWords] = useState('')
  const foods = useFoodSearch(words)
  return (
    <section aria-label="Add a food" className="flex flex-col gap-2 rounded-3xl border border-line bg-surface p-3.5">
      <div className="flex items-center gap-2">
        <input autoFocus value={words} onChange={(event) => setWords(event.target.value)} placeholder="Search foods"
          aria-label="Search foods" className="h-11 flex-1 rounded-full border border-line bg-ground px-4 text-chalk outline-none focus:border-lime" />
        <button type="button" onClick={onClose} className="text-sm text-muted">Cancel</button>
      </div>
      <ul className="flex max-h-64 flex-col gap-1 overflow-y-auto">
        {(words.trim().length >= 2 ? foods.data ?? [] : []).map((food) => (
          <li key={food.id}>
            <button type="button" onClick={() => onPick({ kind: 'FOOD', id: food.id, name: food.name, per100g: food })}
              className="flex w-full flex-col rounded-2xl px-3 py-2 text-left hover:bg-surface-2">
              <span className="text-sm">{food.name}</span>
              <span className="text-xs text-muted">{macroLine(food)} per 100 g</span>
            </button>
          </li>
        ))}
      </ul>
    </section>
  )
}

function RecipePicker({ onPick, onClose }: { onPick: (item: Omit<Ingredient, 'grams'>) => void; onClose: () => void }) {
  const recipes = useRecipes()
  return (
    <section aria-label="Add a sub-recipe" className="flex flex-col gap-2 rounded-3xl border border-line bg-surface p-3.5">
      <div className="flex items-center justify-between">
        <span className="text-sm font-semibold">My recipes</span>
        <button type="button" onClick={onClose} className="text-sm text-muted">Cancel</button>
      </div>
      {recipes.data?.length === 0 && <p className="text-sm text-muted">No recipes yet.</p>}
      <ul className="flex flex-col gap-1">
        {(recipes.data ?? []).map((recipe) => (
          <li key={recipe.id}>
            <button type="button" onClick={() => onPick({ kind: 'RECIPE', id: recipe.id, name: recipe.name, per100g: recipe.per100g })}
              className="flex w-full flex-col rounded-2xl px-3 py-2 text-left hover:bg-surface-2">
              <span className="text-sm">{recipe.name}</span>
              <span className="text-xs text-muted">{macroLine(recipe.per100g)} per 100 g</span>
            </button>
          </li>
        ))}
      </ul>
    </section>
  )
}
