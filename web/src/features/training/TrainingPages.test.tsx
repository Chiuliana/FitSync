import { act, render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { BENCH, clientDay, NO_PLAN, URL } from '../../test/clientDay'
import { renderApp } from '../../test/renderApp'
import { RestTimer } from './RestTimer'
import type { ExerciseHistory, Workout } from './types'

const EXERCISES = [
  { id: BENCH, name: 'Barbell Bench Press', muscleGroup: 'CHEST', equipment: 'BARBELL', type: 'COMPOUND', weightStepKg: 2.5 },
  { id: 'squat', name: 'Barbell Back Squat', muscleGroup: 'QUADRICEPS', equipment: 'BARBELL', type: 'COMPOUND', weightStepKg: 2.5 },
  { id: 'curl', name: 'Dumbbell Curl', muscleGroup: 'BICEPS', equipment: 'DUMBBELL', type: 'ISOLATION', weightStepKg: 1 },
]
const COACH = [{ id: 'l1', coachId: 'c1', coachEmail: 'maria@example.com', status: 'ACTIVE' }]
const set = (id: string, weightKg: number, reps: number, rpe: number | null = 8) => ({ id, weightKg, reps, rpe, warmup: false })
const HISTORY: ExerciseHistory = {
  exerciseId: BENCH,
  maxWeight: { weightKg: 82.5, workoutId: 'w3', achievedAt: '2026-12-02T18:00:00Z' },
  workouts: [
    { workoutId: 'w3', completedAt: '2026-12-02T18:00:00Z', sets: [set('a', 82.5, 6, 9), set('b', 80, 8, 8)] },
    { workoutId: 'w2', completedAt: '2026-11-28T18:00:00Z', sets: [set('c', 80, 8, 7), set('d', 80, 8, 8)] },
    { workoutId: 'w1', completedAt: '2026-11-25T18:00:00Z', sets: [set('e', 77.5, 8, 7)] },
  ],
}
const workout = (part: Partial<Workout> = {}): Workout => ({ id: 'w9', startedAt: new Date().toISOString(), completedAt: null,
  notes: null, exercises: [], canUndo: false, canRedo: false, ...part })

/** The client's day with the full catalogue, a coach, and the bench history. */
const day = (overrides = {}) => clientDay({
  [URL.exercises]: () => ({ status: 200, body: EXERCISES }),
  [URL.coaches]: () => ({ status: 200, body: COACH }),
  [`GET /api/v1/exercises/${BENCH}/history`]: () => ({ status: 200, body: HISTORY }),
  ...overrides,
})

afterEach(() => {
  vi.useRealTimers()
})

describe('workouts', () => {
  it('shows the coach’s plan, the next day as the big card, and starts it with its exercises', async () => {
    const started = workout({ notes: 'Push Day A' })
    const { requests, router } = renderApp('/train', day({
      'POST /api/v1/workouts': () => ({ status: 201, body: started }),
      'POST /api/v1/workouts/w9/exercises': () => ({ status: 201, body: started }),
    }))

    const plan = await screen.findByRole('region', { name: 'Plan' })
    expect(plan).toHaveTextContent('Strength 3×')
    expect(await within(plan).findByText('Assigned by maria · Week 1 of 1')).toBeInTheDocument()
    const thisWeek = screen.getByRole('region', { name: 'Week 1' })
    expect(within(thisWeek).getByText('✓ Done')).toBeInTheDocument()                  // one workout this week: day 1
    expect(within(thisWeek).getByText('Pull Day A')).toBeInTheDocument()
    expect(within(thisWeek).getByRole('button', { name: 'Start Legs Day A' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Train' })).toHaveAttribute('aria-current', 'page')

    await userEvent.click(screen.getByRole('button', { name: 'Start Push Day A' }))      // the up-next card

    await waitFor(() => expect(router.state.location.pathname).toBe('/workouts/w9'))
    expect(requests.find((request) => request.url === '/api/v1/workouts')?.body).toEqual({ notes: 'Push Day A' })
    expect(requests.filter((request) => request.url === '/api/v1/workouts/w9/exercises').map((request) => request.body))
      .toEqual([{ exerciseId: BENCH }])
  })

  it('lets a client without a plan start a free workout', async () => {
    const { requests, router } = renderApp('/train', day({
      [URL.plan]: NO_PLAN,
      'POST /api/v1/workouts': () => ({ status: 201, body: workout() }),
    }))

    expect(await screen.findByText(/No plan from a coach yet/)).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: /Free workout/ }))

    await waitFor(() => expect(router.state.location.pathname).toBe('/workouts/w9'))
    expect(requests.find((request) => request.method === 'POST')?.body).toEqual({})
  })
})

describe('the exercise library', () => {
  it('searches by name and filters by body part', async () => {
    renderApp('/exercises', day())
    const user = userEvent.setup()

    expect(await screen.findByRole('link', { name: /Barbell Bench Press/ })).toHaveAttribute('href', `/exercises/${BENCH}`)
    expect(screen.getAllByRole('listitem')).toHaveLength(3)
    expect(screen.getAllByRole('img', { name: 'Barbell illustration' })).toHaveLength(2)

    await user.click(screen.getByRole('button', { name: 'Legs' }))
    expect(screen.getAllByRole('listitem')).toHaveLength(1)
    expect(screen.getByText('Barbell Back Squat')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'All' }))
    await user.type(screen.getByLabelText('Search exercises'), 'curl')
    expect(screen.getAllByRole('listitem')).toHaveLength(1)
    expect(screen.getByText('Dumbbell · Isolation')).toBeInTheDocument()
  })
})

describe('an exercise', () => {
  it('shows the illustration, the next target with its strategy, the record, and starts a workout with it', async () => {
    const started = workout()
    const { requests, router } = renderApp(`/exercises/${BENCH}`, day({
      [URL.benchSuggestion]: () => ({ status: 200, body: { id: 's1', exerciseId: BENCH, weightKg: 82.5, targetReps: 6,
        reason: 'INCREASE', status: 'PROPOSED', proposedWeightKg: 82.5, proposedReps: 6 } }),
      'POST /api/v1/workouts': () => ({ status: 201, body: started }),
      'POST /api/v1/workouts/w9/exercises': () => ({ status: 201, body: started }),
    }))
    const user = userEvent.setup()

    expect(await screen.findByRole('heading', { name: 'Barbell Bench Press' })).toBeInTheDocument()
    expect(screen.getByText('Default illustration')).toBeInTheDocument()
    expect(screen.getByText('Chest · Barbell · Compound · step 2.5 kg')).toBeInTheDocument()
    const target = screen.getByRole('region', { name: 'Next target' })
    expect(await within(target).findByText('RPE-based progression')).toBeInTheDocument()   // the profile's goal is cut
    expect(target).toHaveTextContent('Increase · 82.5 kg × 6')
    const best = await screen.findByRole('region', { name: 'Your best and last' })
    expect(best).toHaveTextContent('Max weight82.5 kg')
    expect(best).toHaveTextContent('82.5 × 6, 80 × 8')

    await user.click(screen.getByRole('button', { name: 'My machine' }))
    expect(screen.getByText(/come in a later version/)).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Start now' }))
    await waitFor(() => expect(router.state.location.pathname).toBe('/workouts/w9'))
    expect(requests.find((request) => request.url === '/api/v1/workouts/w9/exercises')?.body).toEqual({ exerciseId: BENCH })
  })

  it('shows the history, the record on the chart, and the strategy the goal decides', async () => {
    renderApp(`/exercises/${BENCH}/history`, day())
    const user = userEvent.setup()

    const records = await screen.findByRole('region', { name: 'Records' })
    expect(records).toHaveTextContent('Max weight82.5 kg')
    expect(records).toHaveTextContent('Est. 1RM—')                                  // no estimated record sent
    // Epley on each session's best set of up to 12 reps: 77.5 × 8 → 98.2, 82.5 × 6 → 99
    expect(screen.getByRole('img', { name: /^Est\. 1RM from .* kg estimated 1RM over 3 sessions$/ })).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Top set' }))
    expect(screen.getByRole('img', { name: 'Top set from 77.5 to 82.5 kg top set over 3 sessions' })).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Volume' }))
    expect(screen.getByRole('img', { name: 'Volume from 620 to 1,135 kg volume over 3 sessions' })).toBeInTheDocument()

    const sessions = screen.getByRole('list', { name: 'Sessions' })
    expect(within(sessions).getAllByRole('listitem')[0]).toHaveTextContent('82.5 × 6, 80 × 8RPE 8–9')
    expect(await screen.findByText('RPE-based')).toHaveAttribute('aria-current', 'true')
  })
})

describe('the active workout', () => {
  const W = '/api/v1/workouts/w9'
  const twoExercises = () => workout({ notes: 'Push Day A', exercises: [
    { id: 's1', exerciseId: BENCH, sets: [set('x1', 80, 8, 8)] },
    { id: 's2', exerciseId: 'curl', sets: [] },
  ] })

  it('changes a logged set, and moves to the next exercise', async () => {
    let current = twoExercises()
    const { requests } = renderApp('/workouts/w9', day({
      [`GET ${W}`]: () => ({ status: 200, body: current }),
      [`PUT ${W}/sets/x1`]: (body: unknown) => {
        const change = body as { reps: number }
        current = { ...current, canUndo: true, exercises: current.exercises.map((exercise) => exercise.id !== 's1' ? exercise
          : { ...exercise, sets: [set('x1', 80, change.reps, 8)] }) }
        return { status: 200, body: current }
      },
    }))
    const user = userEvent.setup()

    expect(await screen.findByRole('heading', { name: 'Push Day A' })).toBeInTheDocument()
    const bench = await screen.findByRole('region', { name: 'Barbell Bench Press' })
    await user.click(within(bench).getByRole('button', { name: 'Change set 1' }))
    expect(within(bench).getByLabelText('Reps')).toHaveTextContent('8')
    await user.click(within(bench).getByRole('button', { name: 'More reps' }))
    await user.click(within(bench).getByRole('button', { name: 'Save set 1' }))

    expect(await within(bench).findByText('× 9')).toBeInTheDocument()
    expect(within(bench).getByRole('button', { name: 'Log set 2' })).toBeInTheDocument()   // back to the next set
    expect(requests.find((request) => request.method === 'PUT')?.body).toEqual({ weightKg: 80, reps: 9, rpe: 8, warmup: false })

    await user.click(screen.getByRole('button', { name: /Next exercise/ }))
    expect(await screen.findByRole('region', { name: 'Dumbbell Curl' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: '2. Dumbbell Curl' })).toHaveAttribute('aria-current', 'step')
    await user.click(screen.getByRole('button', { name: '1. Barbell Bench Press' }))
    expect(screen.getByRole('region', { name: 'Barbell Bench Press' })).toBeInTheDocument()
  })

  it('opens the rest timer with the next set, and closes it', async () => {
    renderApp('/workouts/w9', day({ [`GET ${W}`]: () => ({ status: 200, body: twoExercises() }) }))
    const user = userEvent.setup()

    await user.click(await screen.findByRole('button', { name: /^Rest/ }))
    const timer = screen.getByRole('dialog', { name: 'Rest timer' })
    expect(within(timer).getByRole('img', { name: '1:30 of rest left' })).toBeInTheDocument()
    expect(timer).toHaveTextContent('Set 1 done · Barbell Bench Press')
    expect(timer).toHaveTextContent('Set 2 · 80 kg × 8 reps')

    await user.click(within(timer).getByRole('button', { name: 'Skip rest' }))
    expect(screen.queryByRole('dialog')).toBeNull()
  })
})

describe('the rest timer', () => {
  it('counts down, takes ±15 seconds and a pause, and says when to lift', () => {
    vi.useFakeTimers()
    const vibrate = vi.fn()
    Object.defineProperty(navigator, 'vibrate', { value: vibrate, configurable: true })
    render(<RestTimer title="Set 1 done" upNext="80 kg × 8 reps" equipment="BARBELL" seconds={20} onClose={() => {}} />)

    const left = () => screen.getByRole('img', { name: /of rest left/ }).getAttribute('aria-label')
    act(() => { vi.advanceTimersByTime(1000) })
    act(() => { vi.advanceTimersByTime(1000) })
    expect(left()).toBe('0:18 of rest left')

    act(() => { screen.getByRole('button', { name: 'Subtract 15 seconds' }).click() })
    expect(left()).toBe('0:03 of rest left')
    act(() => { screen.getByRole('button', { name: 'Add 15 seconds' }).click() })
    expect(left()).toBe('0:18 of rest left')
    act(() => { screen.getByRole('button', { name: 'Pause' }).click() })
    act(() => { vi.advanceTimersByTime(5000) })
    expect(left()).toBe('0:18 of rest left')                                              // paused
    act(() => { screen.getByRole('button', { name: 'Resume' }).click() })
    for (let second = 0; second < 18; second++) {
      act(() => { vi.advanceTimersByTime(1000) })
    }

    expect(screen.getByText(/time to lift/)).toBeInTheDocument()
    expect(vibrate).toHaveBeenCalled()
  })
})

describe('the finished workout', () => {
  it('shows the totals, the new record, the next targets for the coach to review, and who sees it', async () => {
    const done = workout({ id: 'w3', notes: 'Push Day A', startedAt: '2026-12-02T17:00:00Z', completedAt: '2026-12-02T17:58:00Z',
      exercises: [{ id: 's1', exerciseId: BENCH, sets: [set('a', 82.5, 6, 9), set('b', 80, 8, 8)] }] })
    renderApp('/workouts/w3', day({
      'GET /api/v1/workouts/w3': () => ({ status: 200, body: done }),
      [URL.benchSuggestion]: () => ({ status: 200, body: { id: 's2', exerciseId: BENCH, weightKg: 82.5, targetReps: 7,
        reason: 'HOLD', status: 'PROPOSED', proposedWeightKg: 82.5, proposedReps: 7 } }),
    }))

    expect(await screen.findByRole('heading', { name: 'Push Day A' })).toBeInTheDocument()
    expect(screen.getByRole('region', { name: 'Totals' })).toHaveTextContent('Duration58 minVolume1,135 kgSets2')
    expect(await screen.findByRole('region', { name: 'Personal records' })).toHaveTextContent('1 personal recordBarbell Bench Press 82.5 kg')
    expect(await screen.findByText('Sent to your coach for review')).toBeInTheDocument()
    expect(await screen.findByText('RPE-based · 82.5 → 82.5 kg × 7')).toBeInTheDocument()
    expect(screen.getByText('Hold')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: /Who sees this workout/ })).toHaveTextContent('Workouts visibility: Friends')
  })
})

