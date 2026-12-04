import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { ClientLayout } from '../../app/ClientLayout'
import { daysBetween, localToday } from '../../shared/dates'
import { ArrowRightIcon, DumbbellIcon, HistoryIcon } from '../../shared/ui/icons'
import { useMyCoaches, useMyPlan, useWeek } from '../today/api'
import { nextPlanDay } from '../today/planDay'
import type { PlanAssignment, PlanDay } from '../today/types'
import { useExercises, useStartWorkout, useWorkoutHistory, type WorkoutStart } from './api'
import { WorkoutRow } from './WorkoutRow'
import { muscle } from './labels'
import type { Exercise } from './types'

/**
 * Workouts (ui-design canvas: Workouts; FR-05, FR-17): the coach's plan, its weeks, the next day as the big card and
 * the week's other days; each day starts a workout with its exercises. Without a plan the client trains freely. The
 * last three completed workouts open with their sets; all of them are in History (FR-08), an exercise's own history in
 * the library. The design's custom routines have no backend: a free workout stands in for them.
 */
export function WorkoutsPage() {
  const today = localToday()
  const plan = useMyPlan()
  const week = useWeek(today)
  const exercises = useExercises()
  const start = useStartWorkout()
  const navigate = useNavigate()
  const catalogue = new Map((exercises.data ?? []).map((exercise) => [exercise.id, exercise]))
  const doneThisWeek = week.data?.summary.workouts ?? 0
  const history = useWorkoutHistory()
  const recent = (history.data ?? []).slice(0, 3)

  const begin = (what: WorkoutStart) =>
    start.mutate(what, { onSuccess: (workout) => navigate(`/workouts/${workout.id}`) })
  const startDay = (day: PlanDay) => begin({ name: day.name, exerciseIds: day.exercises.map((item) => item.exerciseId) })

  return (
    <ClientLayout>
      <header className="flex items-center justify-between">
        <h1 className="font-display text-[30px] font-bold tracking-[-0.02em]">Workouts</h1>
        <span className="flex gap-2">
          <Link to="/train/history" aria-label="Workout history"
            className="flex size-11 items-center justify-center rounded-full bg-surface text-chalk">
            <HistoryIcon size={18} />
          </Link>
          <Link to="/exercises" aria-label="Exercise library"
            className="flex size-11 items-center justify-center rounded-full bg-surface text-chalk">
            <DumbbellIcon size={18} />
          </Link>
        </span>
      </header>

      {start.error && <p role="alert" className="text-sm text-danger">{start.error.message}</p>}
      {plan.isPending && <p className="text-muted">Loading…</p>}
      {plan.isError && <p role="alert" className="text-danger">{plan.error.message}</p>}
      {plan.data === null && (
        <p className="rounded-3xl bg-surface p-4 text-sm text-muted">
          No plan from a coach yet. Start a free workout, or look through the exercises.
        </p>
      )}
      {plan.data && (
        <PlanView assignment={plan.data} today={today} doneThisWeek={doneThisWeek} catalogue={catalogue}
          busy={start.isPending} onStart={startDay} />
      )}

      {!plan.isPending && (
        <button type="button" disabled={start.isPending} onClick={() => begin({})}
          className="flex h-[72px] items-center justify-center gap-2.5 rounded-3xl border-[1.5px] border-dashed border-[#3a3b40] text-[13px] text-muted disabled:opacity-60">
          <span aria-hidden="true" className="flex size-10 items-center justify-center rounded-full bg-surface text-xl text-chalk">+</span>
          Free workout
        </button>
      )}

      {recent.length > 0 && (
        <section aria-labelledby="recent-title" className="flex flex-col gap-2">
          <div className="flex items-baseline justify-between">
            <h2 id="recent-title" className="text-base font-semibold">Recent workouts</h2>
            <Link to="/train/history" className="text-[13px] text-lime">See all</Link>
          </div>
          {recent.map((workout) => <WorkoutRow key={workout.id} workout={workout} catalogue={catalogue} />)}
        </section>
      )}
    </ClientLayout>
  )
}

interface PlanViewProps {
  assignment: PlanAssignment
  today: string
  doneThisWeek: number
  catalogue: Map<string, Exercise>
  busy: boolean
  onStart: (day: PlanDay) => void
}

function PlanView({ assignment, today, doneThisWeek, catalogue, busy, onStart }: PlanViewProps) {
  const coaches = useMyCoaches()
  const weeks = assignment.plan.weeks
  const currentIndex = weeks.length === 0 ? 0
    : Math.floor(Math.max(0, daysBetween(assignment.startDate, today)) / 7) % weeks.length
  const [shownIndex, setShownIndex] = useState(currentIndex)
  const next = nextPlanDay(assignment, today, doneThisWeek)
  const coach = coaches.data?.find((link) => link.coachId === assignment.coachId)
  const coachName = coach?.coachEmail.split('@')[0] ?? 'your coach'
  const shown = weeks[shownIndex]
  const isCurrent = shownIndex === currentIndex

  return (
    <>
      <section aria-label="Plan" className="flex items-center gap-3 rounded-3xl bg-surface px-3.5 py-3">
        <span aria-hidden="true"
          className="flex size-10 items-center justify-center rounded-full bg-line text-[13px] font-semibold text-olive-text">
          {coachName.slice(0, 2).toUpperCase()}
        </span>
        <span className="flex min-w-0 flex-1 flex-col gap-0.5">
          <b className="truncate text-sm">{assignment.plan.name}</b>
          <span className="text-xs text-muted">Assigned by {coachName} · Week {currentIndex + 1} of {weeks.length}</span>
        </span>
        {weeks.length > 0 && (
          <span className="text-[13px] font-semibold text-lime">{Math.round(((currentIndex + 1) / weeks.length) * 100)}%</span>
        )}
      </section>

      {weeks.length > 1 && (
        <div role="group" aria-label="Weeks" className="flex gap-2 overflow-x-auto">
          {weeks.map((week, index) => {
            const on = index === shownIndex
            return (
              <button key={week.number} type="button" aria-pressed={on} onClick={() => setShownIndex(index)}
                className={`h-[34px] shrink-0 rounded-full px-3.5 text-[13px] ${on ? 'bg-chalk font-semibold text-ground' : 'bg-surface text-muted'}`}>
                {on ? `Week ${week.number}` : `W${week.number}`}
              </button>
            )
          })}
        </div>
      )}

      {isCurrent && next && (
        <button type="button" disabled={busy} onClick={() => onStart(next.day)} aria-label={`Start ${next.day.name}`}
          className="flex flex-col gap-3 rounded-[28px] bg-lime p-[18px] text-left text-ground disabled:opacity-70">
          <span className="flex items-center justify-between text-xs font-semibold">
            <span>Up next · Day {next.dayNumber}</span>
            <span aria-hidden="true" className="flex size-8 items-center justify-center rounded-full bg-ground/15">
              <ArrowRightIcon size={16} />
            </span>
          </span>
          <span className="flex items-end justify-between gap-3">
            <span className="flex flex-col gap-1">
              <span className="font-display text-[28px] leading-none font-bold">{next.day.name}</span>
              <span className="text-xs">{muscles(next.day, catalogue) || exerciseCount(next.day)}</span>
            </span>
            <span aria-hidden="true" className="flex h-[30px] w-[120px] gap-[3px]">
              {Array.from({ length: next.daysPerWeek }, (_, index) => (
                <span key={index} className={`flex-1 rounded-[2px] ${index < doneThisWeek ? 'bg-ground' : 'bg-ground/30'}`} />
              ))}
            </span>
          </span>
        </button>
      )}

      {shown && (
        <section aria-label={`Week ${shown.number}`} className="grid grid-cols-2 gap-2.5">
          {shown.days.map((day, index) => {
            if (isCurrent && next && index === next.dayNumber - 1) {
              return null
            }
            const done = isCurrent && index < Math.min(doneThisWeek, shown.days.length)
            return done ? (
              <div key={day.id} className="flex h-[150px] flex-col justify-between rounded-3xl bg-surface p-3.5">
                <span className="flex justify-between text-xs"><span className="text-lime">✓ Done</span>
                  <span className="text-muted">Day {index + 1}</span></span>
                <DayText day={day} catalogue={catalogue} />
              </div>
            ) : (
              <button key={day.id} type="button" disabled={busy} onClick={() => onStart(day)} aria-label={`Start ${day.name}`}
                className="flex h-[150px] flex-col justify-between rounded-3xl bg-surface p-3.5 text-left text-chalk disabled:opacity-60">
                <span className="flex justify-between text-xs text-muted"><span>{isCurrent ? 'Upcoming' : `Week ${shown.number}`}</span>
                  <span>Day {index + 1}</span></span>
                <DayText day={day} catalogue={catalogue} />
              </button>
            )
          })}
        </section>
      )}
    </>
  )
}

function DayText({ day, catalogue }: { day: PlanDay; catalogue: Map<string, Exercise> }) {
  return (
    <span className="flex flex-col gap-1">
      <b className="text-[17px]">{day.name}</b>
      <span className="text-xs text-muted">{muscles(day, catalogue)}</span>
      <span className="text-xs text-muted">{exerciseCount(day)}</span>
    </span>
  )
}

/** "Chest · Shoulders · Triceps": the day's first three muscle groups. */
function muscles(day: PlanDay, catalogue: Map<string, Exercise>): string {
  const groups = day.exercises.map((item) => catalogue.get(item.exerciseId)?.muscleGroup).filter((group): group is string => !!group)
  return [...new Set(groups)].slice(0, 3).map(muscle).join(' · ')
}

function exerciseCount(day: PlanDay): string {
  return `${day.exercises.length} ${day.exercises.length === 1 ? 'exercise' : 'exercises'}`
}
