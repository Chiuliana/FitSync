import { useState, type ReactNode } from 'react'
import { Link, useSearchParams } from 'react-router'
import { addDays, localToday, shortDay } from '../../shared/dates'
import { exerciseMeta } from '../training/labels'
import { useExercises } from '../training/api'
import { useCoachLinks } from './api'
import { CoachLayout } from './CoachLayout'
import { prescription, step, type DraftExercise } from './planDraft'
import { useAssignTemplate, useTemplate, useTemplates } from './plansApi'
import { TemplatesSidebar } from './TemplatesSidebar'
import type { PlanExercise, PlanTemplate } from './types'

/**
 * Plan templates (ui-design canvas: PlanBuilder; FR-17): one template at a time, week by week, and the panel that
 * assigns it to a client. Assigning clones the template on the backend (the Prototype pattern); "Adjust for this
 * client" changes sets and reps on the copy only, and the template stays as it is. Templates are not edited after they
 * are saved (the API has no update): Duplicate opens a copy in the builder. The design's 1RMs, machine swap, approval
 * switch, deload labels and client counts are not in the API.
 */
export function PlanTemplatesPage() {
  const [params, setParams] = useSearchParams()
  const templates = useTemplates()
  const openId = params.get('id') ?? templates.data?.[0]?.id ?? null
  const template = useTemplate(openId)
  const [week, setWeek] = useState(0)
  const [changes, setChanges] = useState<Map<string, DraftExercise>>(new Map())
  const [adjusting, setAdjusting] = useState(false)

  return (
    <CoachLayout sidebar={<TemplatesSidebar openId={openId} />}>
      {templates.isError && <p role="alert" className="text-danger">{templates.error.message}</p>}
      {templates.data?.length === 0 && (
        <section className="flex flex-col items-start gap-3 rounded-[28px] bg-surface p-6">
          <h1 className="font-display text-3xl font-bold">Plan templates</h1>
          <p className="text-sm text-muted">Build a plan once, then give each client their own copy.</p>
          <Link to="/coach/templates/new" className="inline-flex h-11 items-center rounded-full bg-lime px-5 text-sm font-semibold text-ground">
            New template
          </Link>
        </section>
      )}
      {template.data && (
        <div key={template.data.id} className="flex flex-wrap items-start gap-6">
          <div className="flex min-w-0 flex-[999_1_560px] flex-col gap-5">
            <header className="flex flex-wrap items-end justify-between gap-3">
              <div className="flex flex-col gap-1">
                <span className="text-[13px] text-muted">{summary(template.data)}</span>
                <h1 className="font-display text-4xl font-bold tracking-[-0.02em]">{template.data.name}</h1>
              </div>
              <Link to={`/coach/templates/new?from=${template.data.id}`} className="inline-flex h-11 items-center rounded-full bg-surface px-[18px] text-sm text-chalk">
                Duplicate
              </Link>
            </header>
            <WeekTabs count={template.data.weeks.length} week={week} onWeek={setWeek} />
            <WeekDays template={template.data} week={Math.min(week, template.data.weeks.length - 1)}
              changes={adjusting ? changes : null}
              onChange={(id, exercise) => setChanges((now) => new Map(now).set(id, exercise))} />
          </div>
          <AssignPanel template={template.data} changes={changes} adjusting={adjusting}
            onAdjusting={(on) => { setAdjusting(on); if (!on) setChanges(new Map()) }}
            onAssigned={() => { setAdjusting(false); setChanges(new Map()); setParams({ id: template.data!.id }) }} />
        </div>
      )}
    </CoachLayout>
  )
}

/** "Template · 8 weeks · up to 4 days a week" */
function summary(template: PlanTemplate): string {
  const days = Math.max(...template.weeks.map((week) => week.days.length))
  return `Template · ${template.weeks.length} ${template.weeks.length === 1 ? 'week' : 'weeks'} · up to ${days} ${days === 1 ? 'day' : 'days'} a week`
}

export function WeekTabs({ count, week, onWeek, children }: { count: number; week: number; onWeek: (week: number) => void;
  children?: ReactNode }) {
  return (
    <div role="group" aria-label="Weeks" className="flex flex-wrap gap-1.5">
      {Array.from({ length: count }, (_, index) => (
        <button key={index} type="button" aria-pressed={index === week} onClick={() => onWeek(index)}
          className={`h-9 rounded-full px-4 text-[13px] ${index === week ? 'bg-lime font-semibold text-ground' : 'bg-surface text-muted'}`}>
          Week {index + 1}
        </button>
      ))}
      {children}
    </div>
  )
}

interface WeekDaysProps {
  template: PlanTemplate
  week: number
  /** The client's own prescriptions while adjusting, or null to show the template as it is. */
  changes: Map<string, DraftExercise> | null
  onChange: (planExerciseId: string, exercise: DraftExercise) => void
}

function WeekDays({ template, week, changes, onChange }: WeekDaysProps) {
  const exercises = useExercises()
  const byId = new Map((exercises.data ?? []).map((exercise) => [exercise.id, exercise]))
  return (
    <div className="grid grid-cols-[repeat(auto-fit,minmax(240px,1fr))] gap-3.5">
      {template.weeks[week].days.map((day) => (
        <section key={day.id} aria-label={day.name} className="flex flex-col gap-2 rounded-[28px] bg-[#17181b] p-4">
          <div className="flex items-baseline justify-between">
            <b className="text-base">{day.name}</b>
            <span className="text-xs text-muted">{day.exercises.length} ex.</span>
          </div>
          {day.exercises.map((planned) => {
            const exercise = byId.get(planned.exerciseId)
            const now = changes?.get(planned.id) ?? planned
            const changed = changes?.has(planned.id) && differs(now, planned)
            return (
              <div key={planned.id} className={`flex flex-col gap-1 rounded-[18px] bg-[#1e1f23] p-3 ${changed ? 'ring-1 ring-lime/60' : ''}`}>
                <div className="flex justify-between gap-2">
                  <b className="text-sm">{exercise?.name ?? '…'}</b>
                  <span className="text-[13px] font-semibold">{prescription(now)}</span>
                </div>
                <span className="text-xs text-muted">{exercise ? exerciseMeta(exercise) : ''}</span>
                {changes && (
                  <div className="flex flex-wrap gap-1.5 pt-1">
                    <Stepper label={`Sets of ${exercise?.name ?? 'exercise'}`} value={`${now.sets} sets`}
                      onStep={(by) => onChange(planned.id, step(now, 'sets', by))} />
                    <Stepper label={`Reps of ${exercise?.name ?? 'exercise'}`} value={`${now.minReps}–${now.maxReps} reps`}
                      onStep={(by) => onChange(planned.id, step(step(now, by === 1 ? 'maxReps' : 'minReps', by), by === 1 ? 'minReps' : 'maxReps', by))} />
                  </div>
                )}
              </div>
            )
          })}
        </section>
      ))}
    </div>
  )
}

function differs(now: DraftExercise, planned: PlanExercise): boolean {
  return now.sets !== planned.sets || now.minReps !== planned.minReps || now.maxReps !== planned.maxReps
}

export function Stepper({ label, value, onStep }: { label: string; value: string; onStep: (by: 1 | -1) => void }) {
  return (
    <span role="group" aria-label={label} className="flex items-center gap-1 rounded-full bg-ground px-1 py-0.5">
      <button type="button" aria-label={`Fewer ${label.toLowerCase()}`} onClick={() => onStep(-1)} className="size-7 rounded-full bg-line text-sm">−</button>
      <output className="min-w-[64px] text-center text-xs">{value}</output>
      <button type="button" aria-label={`More ${label.toLowerCase()}`} onClick={() => onStep(1)} className="size-7 rounded-full bg-line text-sm">+</button>
    </span>
  )
}

interface AssignPanelProps {
  template: PlanTemplate
  changes: Map<string, DraftExercise>
  adjusting: boolean
  onAdjusting: (on: boolean) => void
  onAssigned: () => void
}

/** Clone & assign (FR-17): a client among the active ones, a start date the backend accepts, and the changes. */
function AssignPanel({ template, changes, adjusting, onAdjusting, onAssigned }: AssignPanelProps) {
  const today = localToday()
  const links = useCoachLinks()
  const assign = useAssignTemplate()
  const clients = (links.data ?? []).filter((link) => link.status === 'ACTIVE')
  const [clientId, setClientId] = useState('')
  const [startDate, setStartDate] = useState(today)
  const [done, setDone] = useState<string | null>(null)
  const chosen = clientId || clients[0]?.clientId || ''
  const planned = new Map(template.weeks.flatMap((week) => week.days.flatMap((day) => day.exercises)).map((exercise) => [exercise.id, exercise]))
  const changed = [...changes].filter(([id, exercise]) => planned.has(id) && differs(exercise, planned.get(id)!))

  function submit() {
    const name = clients.find((link) => link.clientId === chosen)?.clientEmail.split('@')[0] ?? ''
    assign.mutate({
      templateId: template.id, clientId: chosen, startDate,
      changes: changed.map(([planExerciseId, { sets, minReps, maxReps }]) => ({ planExerciseId, sets, minReps, maxReps })),
    }, {
      onSuccess: () => {
        setDone(`Assigned to ${name}, starting ${shortDay(startDate)}${changed.length > 0 ? ` with ${changed.length} ${changed.length === 1 ? 'change' : 'changes'}` : ''}. The template stays as it is.`)
        onAssigned()
      },
    })
  }

  return (
    <aside aria-label="Assign to client" className="flex min-w-0 flex-[1_1_300px] flex-col gap-3.5 self-start rounded-[28px] bg-surface p-5">
      <h2 className="text-lg font-semibold">Assign to client</h2>
      <p className="text-[13px] leading-normal text-muted">
        The template is cloned for the client. Changes to their copy never affect the original.
      </p>
      {links.data && clients.length === 0 ? (
        <p className="text-sm text-muted">No active clients yet. Invite one on the Clients page.</p>
      ) : (
        <>
          <label className="flex flex-col gap-1.5 text-xs text-muted">
            Client
            <select value={chosen} onChange={(event) => setClientId(event.target.value)}
              className="h-12 rounded-full border border-line bg-ground px-4 text-sm text-chalk">
              {clients.map((link) => <option key={link.clientId} value={link.clientId}>{link.clientEmail.split('@')[0]}</option>)}
            </select>
          </label>
          <label className="flex flex-col gap-1.5 text-xs text-muted">
            Start date
            <input type="date" value={startDate} min={addDays(today, -1)} max={addDays(today, 90)}
              onChange={(event) => setStartDate(event.target.value)}
              className="h-12 rounded-full border border-line bg-ground px-4 text-sm text-chalk [color-scheme:dark]" />
          </label>
          <label className="flex items-center gap-2.5 text-sm">
            <input type="checkbox" checked={adjusting} onChange={(event) => onAdjusting(event.target.checked)}
              className="size-[18px] accent-lime" />
            Adjust sets and reps for this client
          </label>
          {adjusting && (
            <span className="text-xs text-muted">
              {changed.length === 0 ? 'Use − and + on the exercises.' : `${changed.length} ${changed.length === 1 ? 'exercise' : 'exercises'} changed for this client.`}
            </span>
          )}
          {assign.error && <p role="alert" className="text-sm text-danger">{assign.error.message}</p>}
          {done && <p role="status" className="text-sm text-lime">{done}</p>}
          <button type="button" disabled={assign.isPending || !chosen} onClick={submit}
            className="h-[52px] rounded-full bg-lime text-[15px] font-semibold text-ground disabled:opacity-60">
            Clone &amp; assign
          </button>
        </>
      )}
    </aside>
  )
}
