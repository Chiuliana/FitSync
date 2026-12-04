import { useEffect, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { SearchIcon } from '../../shared/ui/icons'
import { useExercises } from '../training/api'
import { exerciseMeta } from '../training/labels'
import { CoachLayout } from './CoachLayout'
import { addDay, addExercise, addWeek, changeDay, draftOf, EMPTY_DRAFT, LIMITS, prescription, problems, removeDay,
  removeWeek, step, type Draft, type DraftDay } from './planDraft'
import { WeekTabs, Stepper } from './PlanTemplatesPage'
import { useCreateTemplate, useTemplate } from './plansApi'
import { TemplatesSidebar } from './TemplatesSidebar'

/**
 * The template builder (ui-design canvas: PlanBuilder; FR-17): a name, weeks of named training days, and exercises
 * from the catalogue with sets and a range of reps. A new week starts as a copy of the last one. Every limit is the
 * backend's, so what the builder lets the coach make, the server accepts. `?from=` starts from a copy of a template
 * (Duplicate). Saving opens the new template, ready to assign.
 */
export function PlanBuilderPage() {
  const [params] = useSearchParams()
  const navigate = useNavigate()
  const source = useTemplate(params.get('from'))
  const create = useCreateTemplate()
  const [draft, setDraft] = useState<Draft>(EMPTY_DRAFT)
  const [week, setWeek] = useState(0)
  const [touched, setTouched] = useState(false)
  const shown = Math.min(week, draft.weeks.length - 1)
  const missing = problems(draft)

  useEffect(() => {
    if (source.data) {
      setDraft(draftOf(source.data, `Copy of ${source.data.name}`.slice(0, LIMITS.name)))
    }
  }, [source.data])

  function save() {
    setTouched(true)
    if (missing.length === 0) {
      create.mutate(draft, { onSuccess: (template) => navigate(`/coach/templates?id=${template.id}`) })
    }
  }

  return (
    <CoachLayout sidebar={<TemplatesSidebar openId={null} />}>
      <header className="flex flex-wrap items-end justify-between gap-3">
        <label className="flex min-w-0 flex-1 flex-col gap-1">
          <span className="text-[13px] text-muted">New template · {draft.weeks.length} {draft.weeks.length === 1 ? 'week' : 'weeks'}</span>
          <input value={draft.name} onChange={(event) => setDraft({ ...draft, name: event.target.value })} maxLength={LIMITS.name}
            placeholder="Template name" aria-label="Template name"
            className="font-display bg-transparent text-4xl font-bold tracking-[-0.02em] text-chalk outline-none placeholder:text-[#55565b]" />
        </label>
        <div className="flex gap-2">
          <Link to="/coach/templates" className="inline-flex h-11 items-center rounded-full bg-surface px-[18px] text-sm text-chalk">Cancel</Link>
          <button type="button" disabled={create.isPending} onClick={save}
            className="h-11 rounded-full bg-chalk px-[18px] text-sm font-semibold text-ground disabled:opacity-60">
            Save template
          </button>
        </div>
      </header>

      <WeekTabs count={draft.weeks.length} week={shown} onWeek={setWeek}>
        <button type="button" disabled={draft.weeks.length >= LIMITS.weeks}
          onClick={() => { setDraft(addWeek(draft)); setWeek(draft.weeks.length) }}
          className="h-9 rounded-full border-[1.5px] border-dashed border-[#3a3b40] px-4 text-[13px] disabled:opacity-40">
          + Week
        </button>
        {draft.weeks.length > 1 && (
          <button type="button" onClick={() => { setDraft(removeWeek(draft, shown)); setWeek(Math.max(0, shown - 1)) }}
            className="h-9 rounded-full px-3 text-[13px] text-danger">
            Remove week {shown + 1}
          </button>
        )}
      </WeekTabs>
      <span className="-mt-3 text-xs text-muted">A new week starts as a copy of the last one.</span>

      <div className="grid grid-cols-[repeat(auto-fit,minmax(260px,1fr))] gap-3.5">
        {draft.weeks[shown].days.map((day, dayIndex) => (
          <DayCard key={`${shown}-${dayIndex}`} day={day} canRemove={draft.weeks[shown].days.length > 1}
            onChange={(change) => setDraft(changeDay(draft, shown, dayIndex, change))}
            onRemove={() => setDraft(removeDay(draft, shown, dayIndex))} />
        ))}
        {draft.weeks[shown].days.length < LIMITS.days && (
          <button type="button" onClick={() => setDraft(addDay(draft, shown))}
            className="min-h-32 rounded-[28px] border-[1.5px] border-dashed border-[#3a3b40] text-sm text-muted">
            + Training day
          </button>
        )}
      </div>

      {touched && missing.length > 0 && (
        <ul role="alert" className="flex flex-col gap-1 text-sm text-danger">
          {missing.map((problem) => <li key={problem}>{problem}</li>)}
        </ul>
      )}
      {create.error && <p role="alert" className="text-sm text-danger">{create.error.message}</p>}
    </CoachLayout>
  )
}

function DayCard({ day, canRemove, onChange, onRemove }: { day: DraftDay; canRemove: boolean;
  onChange: (change: (day: DraftDay) => DraftDay) => void; onRemove: () => void }) {
  const exercises = useExercises()
  const byId = new Map((exercises.data ?? []).map((exercise) => [exercise.id, exercise]))
  const [picking, setPicking] = useState(false)
  const [words, setWords] = useState('')
  const found = (exercises.data ?? []).filter((exercise) => words.trim().length > 0
    && exercise.name.toLowerCase().includes(words.trim().toLowerCase())).slice(0, 6)

  return (
    <section aria-label={day.name || 'Training day'} className="flex flex-col gap-2 rounded-[28px] bg-[#17181b] p-4">
      <div className="flex items-center gap-2">
        <input value={day.name} onChange={(event) => onChange((now) => ({ ...now, name: event.target.value }))}
          maxLength={LIMITS.dayName} aria-label="Day name"
          className="min-w-0 flex-1 rounded-full bg-transparent px-1 text-base font-bold text-chalk outline-none focus:bg-ground" />
        <span className="text-xs text-muted">{day.exercises.length} ex.</span>
        {canRemove && <button type="button" aria-label={`Remove ${day.name}`} onClick={onRemove} className="text-xs text-muted">✕</button>}
      </div>
      {day.exercises.map((planned, index) => {
        const exercise = byId.get(planned.exerciseId)
        const name = exercise?.name ?? 'exercise'
        const update = (next: typeof planned) => onChange((now) => ({
          ...now, exercises: now.exercises.map((existing, at) => (at === index ? next : existing)) }))
        return (
          <div key={`${planned.exerciseId}-${index}`} className="flex flex-col gap-1.5 rounded-[18px] bg-[#1e1f23] p-3">
            <div className="flex justify-between gap-2">
              <b className="text-sm">{exercise?.name ?? '…'}</b>
              <span className="flex items-center gap-2">
                <span className="text-[13px] font-semibold">{prescription(planned)}</span>
                <button type="button" aria-label={`Remove ${name}`} className="text-xs text-muted"
                  onClick={() => onChange((now) => ({ ...now, exercises: now.exercises.filter((_, at) => at !== index) }))}>✕</button>
              </span>
            </div>
            <span className="text-xs text-muted">{exercise ? exerciseMeta(exercise) : ''}</span>
            <div className="flex flex-wrap gap-1.5">
              <Stepper label={`Sets of ${name}`} value={`${planned.sets} sets`} onStep={(by) => update(step(planned, 'sets', by))} />
              <Stepper label={`Lowest reps of ${name}`} value={`from ${planned.minReps}`} onStep={(by) => update(step(planned, 'minReps', by))} />
              <Stepper label={`Highest reps of ${name}`} value={`to ${planned.maxReps}`} onStep={(by) => update(step(planned, 'maxReps', by))} />
            </div>
          </div>
        )
      })}
      {picking ? (
        <div className="flex flex-col gap-1.5 rounded-[18px] border border-line p-2">
          <label className="flex h-10 items-center gap-2 rounded-full bg-ground px-3">
            <span className="text-lime"><SearchIcon size={14} /></span>
            <input autoFocus value={words} onChange={(event) => setWords(event.target.value)} placeholder="Search exercises"
              aria-label="Search exercises" className="min-w-0 flex-1 bg-transparent text-sm text-chalk outline-none" />
            <button type="button" onClick={() => { setPicking(false); setWords('') }} className="text-xs text-muted">Cancel</button>
          </label>
          {found.map((exercise) => (
            <button key={exercise.id} type="button"
              onClick={() => { onChange((now) => addExercise(now, exercise.id)); setPicking(false); setWords('') }}
              className="flex flex-col rounded-2xl px-3 py-1.5 text-left hover:bg-surface-2">
              <span className="text-sm">{exercise.name}</span>
              <span className="text-xs text-muted">{exerciseMeta(exercise)}</span>
            </button>
          ))}
        </div>
      ) : day.exercises.length < LIMITS.exercises && (
        <button type="button" onClick={() => setPicking(true)}
          className="h-10 rounded-full border-[1.5px] border-dashed border-[#3a3b40] text-[13px] text-muted">
          + Exercise
        </button>
      )}
    </section>
  )
}
