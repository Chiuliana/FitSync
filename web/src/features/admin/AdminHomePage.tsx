import { useState } from 'react'
import { useFoodSearch } from '../nutrition/api'
import type { Food } from '../nutrition/types'
import { useExercises } from '../training/api'
import { BODY_PARTS, exerciseMeta } from '../training/labels'
import type { Exercise } from '../training/types'
import { AdminLayout } from './AdminLayout'
import { useSaveExercise, useSaveFood, type ExerciseDraft, type FoodDraft } from './api'

const MUSCLES = ['CHEST', 'BACK', 'SHOULDERS', 'BICEPS', 'TRICEPS', 'QUADRICEPS', 'HAMSTRINGS', 'GLUTES', 'CALVES', 'CORE']
const EQUIPMENT = ['BARBELL', 'DUMBBELL', 'MACHINE', 'CABLE', 'BODYWEIGHT']
const words = (constant: string) => constant[0] + constant.slice(1).toLowerCase()

/**
 * The administrator's catalogue (ui-design canvas: AdminCatalog; FR-02, FR-29): exercises and foods, each added or
 * corrected in an edit panel. The administrator never sees a client's data: every client and coach endpoint refuses
 * the role. Exercise photos are Media, future work.
 */
export function AdminHomePage() {
  const [tab, setTab] = useState<'exercises' | 'foods'>('exercises')
  const exercises = useExercises()
  return (
    <AdminLayout>
      <header className="flex flex-wrap items-end justify-between gap-4">
        <div className="flex flex-col gap-1">
          <span className="text-[13px] text-muted">Administration</span>
          <h1 className="font-display text-4xl font-bold tracking-[-0.02em]">Catalog</h1>
        </div>
        <div role="group" aria-label="Catalogue" className="flex gap-1 rounded-full bg-surface p-1">
          <button type="button" aria-pressed={tab === 'exercises'} onClick={() => setTab('exercises')}
            className={`h-9 rounded-full px-4 text-[13px] ${tab === 'exercises' ? 'bg-chalk font-semibold text-ground' : 'text-muted'}`}>
            Exercises · {exercises.data?.length ?? '…'}
          </button>
          <button type="button" aria-pressed={tab === 'foods'} onClick={() => setTab('foods')}
            className={`h-9 rounded-full px-4 text-[13px] ${tab === 'foods' ? 'bg-chalk font-semibold text-ground' : 'text-muted'}`}>
            Foods
          </button>
        </div>
      </header>

      <section aria-label="About this role" className="flex flex-col gap-1 rounded-[28px] border border-lime/35 bg-surface p-5 text-sm text-[#d4d4ce]">
        <p>Administrators are created by the system: nobody can register as one. They manage accounts and the catalogues,
          and every client and coach screen refuses this role, so an administrator never sees a client’s data.</p>
      </section>

      {tab === 'exercises' ? <Exercises exercises={exercises.data ?? []} error={exercises.error?.message} /> : <Foods />}
    </AdminLayout>
  )
}

function Exercises({ exercises, error }: { exercises: Exercise[]; error?: string }) {
  const [part, setPart] = useState(BODY_PARTS[0].label)
  const [query, setQuery] = useState('')
  const [editing, setEditing] = useState<ExerciseDraft | null>(null)
  const groups = BODY_PARTS.find((option) => option.label === part)?.groups ?? null
  const shown = exercises.filter((exercise) => (groups === null || groups.includes(exercise.muscleGroup))
    && exercise.name.toLowerCase().includes(query.trim().toLowerCase()))
  return (
    <div className="flex flex-wrap items-start gap-5">
      <section aria-label="Exercises" className="flex min-w-0 flex-[3_1_480px] flex-col gap-3 rounded-[28px] bg-[#17181b] p-5">
        <div className="flex flex-wrap items-center gap-1.5">
          {BODY_PARTS.map((option) => (
            <button key={option.label} type="button" aria-pressed={part === option.label} onClick={() => setPart(option.label)}
              className={`h-[34px] rounded-full px-3.5 text-[13px] ${part === option.label ? 'bg-chalk font-semibold text-ground' : 'bg-[#1e1f23]'}`}>
              {option.label}
            </button>
          ))}
          <input type="search" value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Search exercises"
            aria-label="Search exercises"
            className="ml-auto h-[34px] w-48 max-w-full rounded-full border border-line bg-ground px-4 text-sm text-chalk outline-none focus:border-lime" />
          <button type="button" onClick={() => setEditing({ name: '', muscleGroup: 'CHEST', equipment: 'BARBELL', type: 'COMPOUND', weightStepKg: 2.5 })}
            className="h-[34px] rounded-full bg-lime px-3.5 text-[13px] font-semibold text-ground">+ Exercise</button>
        </div>
        {error && <p role="alert" className="text-danger">{error}</p>}
        <div className="overflow-x-auto">
          <table className="w-full min-w-[460px] border-separate border-spacing-y-1.5 text-sm">
            <thead>
              <tr className="text-left text-xs text-muted">
                <th className="px-3 font-medium">Exercise</th>
                <th className="font-medium">Muscle · equipment · type</th>
                <th className="font-medium">Weight step</th>
                <th className="pr-3 text-right font-medium"><span className="sr-only">Edit</span></th>
              </tr>
            </thead>
            <tbody>
              {shown.map((exercise) => (
                <tr key={exercise.id} className="bg-[#1e1f23]">
                  <td className="rounded-l-[18px] p-3 font-semibold">{exercise.name}</td>
                  <td className="text-muted">{exerciseMeta(exercise)}</td>
                  <td>{exercise.weightStepKg} kg</td>
                  <td className="rounded-r-[18px] pr-3 text-right">
                    <button type="button" aria-label={`Edit ${exercise.name}`} onClick={() => setEditing(exercise)}
                      className="h-8 rounded-full bg-line px-3 text-xs">Edit</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {shown.length === 0 && <p className="text-sm text-muted">No exercise matches.</p>}
      </section>
      {editing && <ExerciseForm key={editing.id ?? 'new'} draft={editing} onDone={() => setEditing(null)} />}
    </div>
  )
}

function ExerciseForm({ draft, onDone }: { draft: ExerciseDraft; onDone: () => void }) {
  const [value, setValue] = useState(draft)
  const save = useSaveExercise()
  const field = 'h-10 rounded-xl bg-ground px-3 text-sm text-chalk outline-none'
  return (
    <form aria-label={draft.id ? 'Edit exercise' : 'New exercise'}
      onSubmit={(event) => { event.preventDefault(); save.mutate(value, { onSuccess: onDone }) }}
      className="flex flex-[1_1_280px] flex-col gap-3 rounded-[28px] bg-surface p-5">
      <h2 className="text-lg font-semibold">{draft.id ? 'Edit exercise' : 'New exercise'}</h2>
      <label className="flex flex-col gap-1 text-xs text-muted">Name
        <input value={value.name} onChange={(event) => setValue({ ...value, name: event.target.value })} className={field} />
      </label>
      <label className="flex flex-col gap-1 text-xs text-muted">Muscle group
        <select value={value.muscleGroup} onChange={(event) => setValue({ ...value, muscleGroup: event.target.value })} className={field}>
          {MUSCLES.map((muscle) => <option key={muscle} value={muscle}>{words(muscle)}</option>)}
        </select>
      </label>
      <label className="flex flex-col gap-1 text-xs text-muted">Equipment
        <select value={value.equipment} onChange={(event) => setValue({ ...value, equipment: event.target.value })} className={field}>
          {EQUIPMENT.map((item) => <option key={item} value={item}>{words(item)}</option>)}
        </select>
      </label>
      <div role="group" aria-label="Type" className="flex gap-1.5">
        {['COMPOUND', 'ISOLATION'].map((type) => (
          <button key={type} type="button" aria-pressed={value.type === type} onClick={() => setValue({ ...value, type })}
            className={`h-9 flex-1 rounded-full text-[13px] ${value.type === type ? 'bg-chalk font-semibold text-ground' : 'bg-line'}`}>
            {words(type)}
          </button>
        ))}
      </div>
      <label className="flex flex-col gap-1 text-xs text-muted">Minimum weight step (kg)
        <input type="number" step="0.25" min="0.25" max="50" value={value.weightStepKg}
          onChange={(event) => setValue({ ...value, weightStepKg: Number(event.target.value) })} className={field} />
      </label>
      <p className="text-xs text-muted">Photos of the exercise come with media uploads, in a later version.</p>
      {save.error && <p role="alert" className="text-sm text-danger">{save.error.message}</p>}
      <div className="flex gap-2">
        <button type="button" onClick={onDone} className="h-10 flex-1 rounded-full bg-line text-sm">Cancel</button>
        <button type="submit" disabled={save.isPending} className="h-10 flex-1 rounded-full bg-lime text-sm font-semibold text-ground disabled:opacity-60">Save</button>
      </div>
    </form>
  )
}

function Foods() {
  const [query, setQuery] = useState('')
  const [editing, setEditing] = useState<FoodDraft | null>(null)
  const foods = useFoodSearch(query)
  const shown: Food[] = query.trim().length >= 2 ? foods.data ?? [] : []
  return (
    <div className="flex flex-wrap items-start gap-5">
      <section aria-label="Foods" className="flex min-w-0 flex-[3_1_480px] flex-col gap-3 rounded-[28px] bg-[#17181b] p-5">
        <div className="flex flex-wrap items-center gap-1.5">
          <input type="search" value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Search foods (2 letters or more)"
            aria-label="Search foods"
            className="h-[34px] w-72 max-w-full rounded-full border border-line bg-ground px-4 text-sm text-chalk outline-none focus:border-lime" />
          <button type="button" onClick={() => setEditing({ name: '', kcal: 0, proteinG: 0, carbsG: 0, fatG: 0 })}
            className="ml-auto h-[34px] rounded-full bg-lime px-3.5 text-[13px] font-semibold text-ground">+ Food</button>
        </div>
        {foods.isError && <p role="alert" className="text-danger">{foods.error.message}</p>}
        {query.trim().length < 2 && <p className="text-sm text-muted">Type at least two letters to find a food.</p>}
        {shown.length > 0 && (
          <div className="overflow-x-auto">
            <table className="w-full min-w-[460px] border-separate border-spacing-y-1.5 text-sm">
              <thead>
                <tr className="text-left text-xs text-muted">
                  <th className="px-3 font-medium">Food</th>
                  <th className="font-medium">kcal / 100 g</th>
                  <th className="font-medium">P · C · F</th>
                  <th className="pr-3 text-right font-medium"><span className="sr-only">Edit</span></th>
                </tr>
              </thead>
              <tbody>
                {shown.map((food) => (
                  <tr key={food.id} className="bg-[#1e1f23]">
                    <td className="rounded-l-[18px] p-3 font-semibold">{food.name}</td>
                    <td>{food.kcal}</td>
                    <td className="text-muted">{food.proteinG} · {food.carbsG} · {food.fatG}</td>
                    <td className="rounded-r-[18px] pr-3 text-right">
                      <button type="button" aria-label={`Edit ${food.name}`} onClick={() => setEditing(food)}
                        className="h-8 rounded-full bg-line px-3 text-xs">Edit</button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
      {editing && <FoodForm key={editing.id ?? 'new'} draft={editing} onDone={() => setEditing(null)} />}
    </div>
  )
}

function FoodForm({ draft, onDone }: { draft: FoodDraft; onDone: () => void }) {
  const [value, setValue] = useState(draft)
  const save = useSaveFood()
  const field = 'h-10 rounded-xl bg-ground px-3 text-sm text-chalk outline-none'
  const number = (key: 'kcal' | 'proteinG' | 'carbsG' | 'fatG', label: string) => (
    <label className="flex flex-col gap-1 text-xs text-muted">{label}
      <input type="number" step="0.1" min="0" value={value[key]} onChange={(event) => setValue({ ...value, [key]: Number(event.target.value) })} className={field} />
    </label>
  )
  return (
    <form aria-label={draft.id ? 'Edit food' : 'New food'}
      onSubmit={(event) => { event.preventDefault(); save.mutate(value, { onSuccess: onDone }) }}
      className="flex flex-[1_1_280px] flex-col gap-3 rounded-[28px] bg-surface p-5">
      <h2 className="text-lg font-semibold">{draft.id ? 'Edit food' : 'New food'}</h2>
      <label className="flex flex-col gap-1 text-xs text-muted">Name
        <input value={value.name} onChange={(event) => setValue({ ...value, name: event.target.value })} className={field} />
      </label>
      <div className="grid grid-cols-2 gap-2">
        {number('kcal', 'kcal per 100 g')}
        {number('proteinG', 'Protein (g)')}
        {number('carbsG', 'Carbs (g)')}
        {number('fatG', 'Fat (g)')}
      </div>
      {save.error && <p role="alert" className="text-sm text-danger">{save.error.message}</p>}
      <div className="flex gap-2">
        <button type="button" onClick={onDone} className="h-10 flex-1 rounded-full bg-line text-sm">Cancel</button>
        <button type="submit" disabled={save.isPending} className="h-10 flex-1 rounded-full bg-lime text-sm font-semibold text-ground disabled:opacity-60">Save</button>
      </div>
    </form>
  )
}
