import type { PlanTemplate } from './types'

/** The backend's limits for a template (FR-17), so the builder never offers what the server refuses. */
export const LIMITS = { name: 100, weeks: 12, days: 7, dayName: 50, exercises: 15, sets: 10, reps: 50 }

export interface DraftExercise {
  exerciseId: string
  sets: number
  minReps: number
  maxReps: number
}
export interface DraftDay {
  name: string
  exercises: DraftExercise[]
}
export interface Draft {
  name: string
  weeks: { days: DraftDay[] }[]
}

export const EMPTY_DRAFT: Draft = { name: '', weeks: [{ days: [{ name: 'Day 1', exercises: [] }] }] }

/** A template as a draft, e.g. to duplicate it under a new name. */
export function draftOf(template: PlanTemplate, name: string): Draft {
  return {
    name,
    weeks: template.weeks.map((week) => ({
      days: week.days.map((day) => ({
        name: day.name,
        exercises: day.exercises.map(({ exerciseId, sets, minReps, maxReps }) => ({ exerciseId, sets, minReps, maxReps })),
      })),
    })),
  }
}

/** A new week is a copy of the last one: plans repeat their week, and the coach changes what differs. */
export function addWeek(draft: Draft): Draft {
  if (draft.weeks.length >= LIMITS.weeks) {
    return draft
  }
  const last = draft.weeks[draft.weeks.length - 1]
  return { ...draft, weeks: [...draft.weeks, { days: last.days.map((day) => ({ ...day, exercises: day.exercises.map((exercise) => ({ ...exercise })) })) }] }
}

export function removeWeek(draft: Draft, week: number): Draft {
  return draft.weeks.length > 1 ? { ...draft, weeks: draft.weeks.filter((_, index) => index !== week) } : draft
}

/** Changes one day of one week, leaving the others as they are. */
export function changeDay(draft: Draft, week: number, day: number, change: (day: DraftDay) => DraftDay): Draft {
  return {
    ...draft,
    weeks: draft.weeks.map((current, weekIndex) => weekIndex !== week ? current : {
      days: current.days.map((existing, dayIndex) => (dayIndex === day ? change(existing) : existing)),
    }),
  }
}

export function addDay(draft: Draft, week: number): Draft {
  const days = draft.weeks[week].days
  if (days.length >= LIMITS.days) {
    return draft
  }
  return {
    ...draft,
    weeks: draft.weeks.map((current, index) => index !== week ? current
      : { days: [...days, { name: `Day ${days.length + 1}`, exercises: [] }] }),
  }
}

export function removeDay(draft: Draft, week: number, day: number): Draft {
  return draft.weeks[week].days.length > 1 ? {
    ...draft,
    weeks: draft.weeks.map((current, index) => index !== week ? current : { days: current.days.filter((_, at) => at !== day) }),
  } : draft
}

/** A new exercise starts at 3 × 8–12, the most common prescription. */
export function addExercise(day: DraftDay, exerciseId: string): DraftDay {
  return day.exercises.length >= LIMITS.exercises ? day
    : { ...day, exercises: [...day.exercises, { exerciseId, sets: 3, minReps: 8, maxReps: 12 }] }
}

/** One step of a prescription, kept valid: 1–10 sets, 1–50 reps and the lowest reps never above the highest. */
export function step(exercise: DraftExercise, field: 'sets' | 'minReps' | 'maxReps', by: 1 | -1): DraftExercise {
  const limit = field === 'sets' ? LIMITS.sets : LIMITS.reps
  const value = Math.min(limit, Math.max(1, exercise[field] + by))
  const next = { ...exercise, [field]: value }
  if (field === 'minReps' && next.minReps > next.maxReps) {
    next.maxReps = next.minReps
  }
  if (field === 'maxReps' && next.maxReps < next.minReps) {
    next.minReps = next.maxReps
  }
  return next
}

/** What still keeps the draft from being saved, in the coach's words; empty when it can be saved. */
export function problems(draft: Draft): string[] {
  const found: string[] = []
  if (!draft.name.trim()) {
    found.push('Give the template a name.')
  }
  draft.weeks.forEach((week, weekIndex) => week.days.forEach((day) => {
    if (!day.name.trim()) {
      found.push(`Week ${weekIndex + 1}: every day needs a name.`)
    }
    if (day.exercises.length === 0) {
      found.push(`Week ${weekIndex + 1} · ${day.name || 'a day'}: add at least one exercise.`)
    }
  }))
  return found
}

/** "4 × 6–8", "3 × 5" */
export function prescription(exercise: DraftExercise): string {
  return `${exercise.sets} × ${exercise.minReps === exercise.maxReps ? exercise.minReps : `${exercise.minReps}–${exercise.maxReps}`}`
}
