import { describe, expect, it } from 'vitest'
import { addDay, addExercise, addWeek, changeDay, EMPTY_DRAFT, LIMITS, prescription, problems, removeDay, removeWeek, step } from './planDraft'

describe('the plan draft', () => {
  it('builds days with exercises, and copies the last week for a new one', () => {
    let draft = changeDay(EMPTY_DRAFT, 0, 0, (day) => addExercise({ ...day, name: 'Push A' }, 'ex-bench'))
    draft = addDay(draft, 0)
    draft = addWeek(draft)

    expect(draft.weeks).toHaveLength(2)
    expect(draft.weeks[1].days.map((day) => day.name)).toEqual(['Push A', 'Day 2'])
    expect(draft.weeks[1].days[0].exercises[0]).toEqual({ exerciseId: 'ex-bench', sets: 3, minReps: 8, maxReps: 12 })
    expect(draft.weeks[1].days[0].exercises[0]).not.toBe(draft.weeks[0].days[0].exercises[0])
    expect(removeWeek(draft, 0).weeks).toHaveLength(1)
    expect(removeDay(draft, 0, 1).weeks[0].days).toHaveLength(1)
    expect(removeWeek(EMPTY_DRAFT, 0)).toBe(EMPTY_DRAFT)
  })

  it('keeps a prescription inside the backend’s limits', () => {
    const exercise = { exerciseId: 'x', sets: 10, minReps: 8, maxReps: 8 }
    expect(step(exercise, 'sets', 1).sets).toBe(LIMITS.sets)
    expect(step(exercise, 'minReps', 1)).toMatchObject({ minReps: 9, maxReps: 9 })
    expect(step(exercise, 'maxReps', -1)).toMatchObject({ minReps: 7, maxReps: 7 })
    expect(step({ ...exercise, sets: 1 }, 'sets', -1).sets).toBe(1)
    expect(prescription({ ...exercise, sets: 4, minReps: 6 })).toBe('4 × 6–8')
    expect(prescription(exercise)).toBe('10 × 8')
  })

  it('says what keeps it from being saved', () => {
    expect(problems(EMPTY_DRAFT)).toEqual(['Give the template a name.', 'Week 1 · Day 1: add at least one exercise.'])
    expect(problems(changeDay({ ...EMPTY_DRAFT, name: 'Strength' }, 0, 0, (day) => addExercise(day, 'x')))).toEqual([])
  })
})
