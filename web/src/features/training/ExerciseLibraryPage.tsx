import { useState } from 'react'
import { Link } from 'react-router'
import { ClientLayout } from '../../app/ClientLayout'
import { BackIcon, SearchIcon } from '../../shared/ui/icons'
import { useExercises } from './api'
import { ExerciseIllustration } from './ExerciseIllustration'
import { BODY_PARTS, equipment, kind } from './labels'

/**
 * Exercise library (ui-design canvas: ExerciseLibrary; FR-04): the whole catalogue, searched by name and filtered by
 * body part. Each card shows the default illustration (photos are future work) and opens the exercise.
 */
export function ExerciseLibraryPage() {
  const exercises = useExercises()
  const [query, setQuery] = useState('')
  const [part, setPart] = useState('All')
  const groups = BODY_PARTS.find((item) => item.label === part)?.groups ?? null
  const words = query.trim().toLowerCase()
  const shown = (exercises.data ?? [])
    .filter((exercise) => groups === null || groups.includes(exercise.muscleGroup))
    .filter((exercise) => exercise.name.toLowerCase().includes(words))

  return (
    <ClientLayout>
      <header className="flex items-center gap-3">
        <Link to="/train" aria-label="Back to workouts" className="flex size-11 items-center justify-center rounded-full bg-surface text-chalk">
          <BackIcon size={18} />
        </Link>
        <h1 className="font-display flex-1 text-[26px] font-bold tracking-[-0.02em]">Exercises</h1>
        {exercises.data && <span className="text-[13px] text-muted">{exercises.data.length}</span>}
      </header>
      <label className="flex h-[52px] items-center gap-2.5 rounded-full border border-line bg-surface px-[18px] focus-within:border-lime">
        <span className="text-lime"><SearchIcon size={18} /></span>
        <input type="search" value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Search exercises"
          aria-label="Search exercises" className="min-w-0 flex-1 bg-transparent text-base text-chalk outline-none placeholder:text-[#8a8a83]" />
      </label>
      <div role="group" aria-label="Body part" className="flex gap-2 overflow-x-auto">
        {BODY_PARTS.map((item) => (
          <button key={item.label} type="button" aria-pressed={part === item.label} onClick={() => setPart(item.label)}
            className={`h-9 shrink-0 rounded-full px-3.5 text-[13px] font-semibold ${
              part === item.label ? 'bg-chalk text-ground' : 'bg-surface text-[#d4d4ce]'}`}>
            {item.label}
          </button>
        ))}
      </div>

      {exercises.isPending && <p className="text-muted">Loading…</p>}
      {exercises.isError && <p role="alert" className="text-danger">{exercises.error.message}</p>}
      {exercises.data && shown.length === 0 && <p className="text-sm text-muted">No exercise matches.</p>}
      <ul className="grid grid-cols-2 gap-2.5">
        {shown.map((exercise) => (
          <li key={exercise.id}>
            <Link to={`/exercises/${exercise.id}`}
              className="flex flex-col overflow-hidden rounded-3xl bg-surface-2 text-chalk">
              <span className="flex h-[104px] items-center justify-center bg-[radial-gradient(80%_90%_at_50%_100%,#233d0d_0%,#1b1c1f_75%)]">
                <ExerciseIllustration equipment={exercise.equipment} className="h-[78px] w-[104px]" />
              </span>
              <span className="flex flex-col gap-0.5 px-3 pt-2.5 pb-3">
                <b className="text-sm leading-tight">{exercise.name}</b>
                <span className="text-[11px] text-muted">{equipment(exercise.equipment)} · {kind(exercise.type)}</span>
              </span>
            </Link>
          </li>
        ))}
      </ul>
    </ClientLayout>
  )
}
