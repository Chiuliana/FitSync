import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { createMemoryRouter, RouterProvider } from 'react-router'
import { beforeEach, describe, expect, it } from 'vitest'
import { routes } from '../../app/App'
import { Providers } from '../../app/Providers'
import { fakeBackend } from '../../test/fakeBackend'
import { clientToken } from '../../test/tokens'
import type { Suggestion, Workout } from './types'

const BENCH = { id: 'bench', name: 'Barbell Bench Press', muscleGroup: 'CHEST', equipment: 'BARBELL',
  type: 'COMPOUND', weightStepKg: 2.5 }
const SQUAT = { id: 'squat', name: 'Barbell Back Squat', muscleGroup: 'QUADRICEPS', equipment: 'BARBELL',
  type: 'COMPOUND', weightStepKg: 2.5 }
const W = '/api/v1/workouts/w1'

function suggestion(part: Partial<Suggestion> = {}): Suggestion {
  return { id: 'g1', exerciseId: 'bench', weightKg: 82.5, targetReps: 5, reason: 'INCREASE', status: 'PROPOSED',
    proposedWeightKg: 82.5, proposedReps: 5, ...part }
}

/** The backend's workout, changed by the handlers the way the real one changes it. */
let workout: Workout
let history: Workout[]
let undone: Workout[]
let benchSuggestion: Suggestion | null

function save(next: Workout) {
  history.push(workout)
  undone = []
  workout = { ...next, canUndo: true, canRedo: false }
  return { status: 201, body: workout }
}

function backend() {
  return fakeBackend({
    'GET /api/v1/exercises': () => ({ status: 200, body: [BENCH, SQUAT] }),
    'POST /api/v1/workouts': () => ({ status: 201, body: workout }),
    [`GET ${W}`]: () => ({ status: 200, body: workout }),
    'GET /api/v1/exercises/bench/suggestion': () =>
      benchSuggestion ? { status: 200, body: benchSuggestion }
        : { status: 404, body: { detail: 'No suggestion yet', code: 'training.suggestion.not-found' } },
    'GET /api/v1/exercises/squat/suggestion': () =>
      ({ status: 404, body: { detail: 'No suggestion yet', code: 'training.suggestion.not-found' } }),
    [`POST ${W}/exercises`]: (body) => {
      const { exerciseId } = body as { exerciseId: string }
      return { status: 201, body: (workout = { ...workout,
        exercises: [...workout.exercises, { id: `s-${exerciseId}`, exerciseId, sets: [] }] }) }
    },
    [`POST ${W}/sets`]: (body) => {
      const set = body as { sessionExerciseId: string; reps: number; weightKg: number; rpe: number | null;
        warmup: boolean }
      if (set.weightKg % 2.5 !== 0) {
        return { status: 400, body: { detail: 'The weight must be a multiple of 2.5 kg', code: 'training.set.weight-step' } }
      }
      return save({ ...workout, exercises: workout.exercises.map((e) => e.id !== set.sessionExerciseId ? e
        : { ...e, sets: [...e.sets, { id: `set${history.length}`, reps: set.reps, weightKg: set.weightKg,
          rpe: set.rpe, warmup: set.warmup }] }) })
    },
    [`POST ${W}/undo`]: () => {
      undone.push(workout)
      workout = { ...history.pop()!, canUndo: history.length > 0, canRedo: true }
      return { status: 200, body: workout }
    },
    [`POST ${W}/redo`]: () => {
      history.push(workout)
      workout = { ...undone.pop()!, canUndo: true, canRedo: undone.length > 0 }
      return { status: 200, body: workout }
    },
    [`POST ${W}/complete`]: () => {
      benchSuggestion = suggestion({ id: 'g2', weightKg: 85, proposedWeightKg: 85 })   // the engine ran
      return { status: 200, body: (workout = { ...workout, completedAt: '2026-12-08T19:00:00Z' }) }
    },
  })
}

function renderAt(path: string) {
  render(
    <Providers>
      <RouterProvider router={createMemoryRouter(routes, { initialEntries: [path] })} />
    </Providers>,
  )
}

beforeEach(() => {
  localStorage.setItem('fitsync.accessToken', clientToken())
  workout = { id: 'w1', startedAt: '2026-12-08T18:00:00Z', completedAt: null, notes: null, exercises: [],
    canUndo: false, canRedo: false }
  history = []
  undone = []
  benchSuggestion = suggestion()
})

describe('the active workout', () => {
  it('logs the suggested set with one tap and completes with the next suggestion (the demo flow)', async () => {
    const requests = backend()
    renderAt('/')
    const user = userEvent.setup()

    await user.click(await screen.findByRole('button', { name: 'Start workout' }))
    await user.click(await screen.findByRole('button', { name: '+ Add exercise' }))
    await user.click(screen.getByRole('button', { name: /Barbell Bench Press/ }))

    const bench = await screen.findByRole('region', { name: 'Barbell Bench Press' })
    expect(await within(bench).findByTestId('suggestion')).toHaveTextContent('Increase · 82.5 kg × 5')
    expect(within(bench).getByLabelText('Weight')).toHaveTextContent('82.5 kg')        // prefilled
    expect(within(bench).getByLabelText('Reps')).toHaveTextContent('5')
    expect(screen.getByRole('button', { name: 'Complete workout' })).toBeDisabled()

    await user.click(within(bench).getByRole('button', { name: /^Log set/ }))           // tap 1: done

    expect(await within(bench).findByText('× 5')).toBeInTheDocument()
    expect(requests.find((r) => r.url === `${W}/sets`)?.body).toEqual(
      { sessionExerciseId: 's-bench', weightKg: 82.5, reps: 5, rpe: 8, warmup: false })

    await user.click(screen.getByRole('button', { name: 'Complete workout' }))

    expect(await screen.findByRole('heading', { name: 'Well done!' })).toBeInTheDocument()
    expect(screen.getByRole('region', { name: 'Totals' })).toHaveTextContent('Duration60 minVolume413 kgSets1')
    const next = screen.getByRole('list', { name: 'Next session' })                       // the new suggestion
    expect(await within(next).findByText('Double · 82.5 → 85 kg × 5')).toBeInTheDocument()
    expect(within(next).getByText('Increase')).toBeInTheDocument()
  })

  it('changes the weight, reps and RPE in a few taps, and logs a warm-up without RPE', async () => {
    workout.exercises = [{ id: 's-bench', exerciseId: 'bench', sets: [] }]
    const requests = backend()
    renderAt('/workouts/w1')
    const user = userEvent.setup()
    const bench = await screen.findByRole('region', { name: 'Barbell Bench Press' })
    expect(await within(bench).findByLabelText('Weight')).toHaveTextContent('82.5 kg')

    await user.click(within(bench).getByRole('button', { name: 'Less weight' }))
    await user.click(within(bench).getByRole('button', { name: 'More reps' }))
    await user.click(within(bench).getByRole('button', { name: '9' }))
    await user.click(within(bench).getByRole('button', { name: /^Log set/ }))
    await within(bench).findByText('× 6')

    await user.click(within(bench).getByRole('button', { name: 'More weight' }))
    await user.click(within(bench).getByRole('button', { name: 'Less reps' }))
    await user.click(within(bench).getByLabelText('Warm-up'))
    expect(within(bench).getByRole('button', { name: '9' })).toBeDisabled()
    await user.click(within(bench).getByRole('button', { name: /^Log set/ }))
    await within(bench).findByText('warm-up')

    const sets = requests.filter((r) => r.url === `${W}/sets`).map((r) => r.body)
    expect(sets).toEqual([
      { sessionExerciseId: 's-bench', weightKg: 80, reps: 6, rpe: 9, warmup: false },
      { sessionExerciseId: 's-bench', weightKg: 82.5, reps: 5, rpe: null, warmup: true },
    ])
    expect(within(bench).getByText('W')).toBeInTheDocument()                              // warm-ups are not numbered
  })

  it('undoes and redoes the last set (Command pattern on the backend)', async () => {
    workout.exercises = [{ id: 's-bench', exerciseId: 'bench', sets: [] }]
    backend()
    renderAt('/workouts/w1')
    const user = userEvent.setup()
    const bench = await screen.findByRole('region', { name: 'Barbell Bench Press' })
    expect(screen.getByRole('button', { name: 'Undo' })).toBeDisabled()

    await user.click(await within(bench).findByRole('button', { name: /^Log set/ }))
    await within(bench).findByText('× 5')
    await user.click(screen.getByRole('button', { name: 'Undo' }))

    expect(await screen.findByRole('button', { name: 'Redo' })).toBeEnabled()
    expect(within(bench).queryByText('× 5')).toBeNull()
    await user.click(screen.getByRole('button', { name: 'Redo' }))
    expect(await within(bench).findByText('× 5')).toBeInTheDocument()
  })

  it('shows the backend’s reason when a set is refused, and removes a set', async () => {
    benchSuggestion = suggestion({ weightKg: 81 })                // not on the 2.5 kg step
    workout.exercises = [{ id: 's-bench', exerciseId: 'bench',
      sets: [{ id: 'old', reps: 5, weightKg: 80, rpe: 8, warmup: false }] }]
    const requests = fakeBackend({
      'GET /api/v1/exercises': () => ({ status: 200, body: [BENCH] }),
      [`GET ${W}`]: () => ({ status: 200, body: workout }),
      'GET /api/v1/exercises/bench/suggestion': () => ({ status: 200, body: benchSuggestion }),
      [`POST ${W}/sets`]: () =>
        ({ status: 400, body: { detail: 'The weight must be a multiple of 2.5 kg', code: 'training.set.weight-step' } }),
      [`DELETE ${W}/sets/old`]: () => ({ status: 200, body: (workout = { ...workout,
        exercises: [{ id: 's-bench', exerciseId: 'bench', sets: [] }], canUndo: true }) }),
    })
    renderAt('/workouts/w1')
    const user = userEvent.setup()
    const bench = await screen.findByRole('region', { name: 'Barbell Bench Press' })

    await user.click(await within(bench).findByRole('button', { name: /^Log set/ }))
    expect(await screen.findByRole('alert')).toHaveTextContent('The weight must be a multiple of 2.5 kg')

    await user.click(within(bench).getByRole('button', { name: 'Remove set 1' }))
    await waitFor(() => expect(within(bench).getByLabelText('Weight')).toHaveTextContent('81 kg'))   // prefilled again from the suggestion
    expect(requests.some((r) => r.method === 'DELETE')).toBe(true)
  })

  it('says when the coach set or paused the next target', async () => {
    workout.exercises = [{ id: 's-bench', exerciseId: 'bench', sets: [] }]
    benchSuggestion = suggestion({ status: 'BLOCKED', weightKg: null, targetReps: null })
    backend()
    renderAt('/workouts/w1')

    const bench = await screen.findByRole('region', { name: 'Barbell Bench Press' })
    expect(await within(bench).findByTestId('suggestion')).toHaveTextContent('Paused by your coach')
    expect(within(bench).getByLabelText('Weight')).toHaveTextContent('0 kg')
  })

  it('searches the catalogue, can cancel, and shows an exercise without a suggestion', async () => {
    backend()
    renderAt('/workouts/w1')
    const user = userEvent.setup()

    await user.click(await screen.findByRole('button', { name: '+ Add exercise' }))
    await user.type(screen.getByLabelText('Search exercises'), 'zzz')
    expect(screen.getByText('No exercise matches “zzz”.')).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Cancel' }))
    await user.click(screen.getByRole('button', { name: '+ Add exercise' }))
    await user.type(screen.getByLabelText('Search exercises'), 'squat')
    expect(screen.queryByRole('button', { name: /Bench/ })).toBeNull()
    await user.click(screen.getByRole('button', { name: /Barbell Back Squat/ }))

    const squat = await screen.findByRole('region', { name: 'Barbell Back Squat' })
    expect(await within(squat).findByRole('button', { name: /^Log set/ })).toBeInTheDocument()
    expect(within(squat).queryByTestId('suggestion')).toBeNull()
    expect(within(squat).getByLabelText('Reps')).toHaveTextContent('8')
  })

  it('opens a completed workout as its summary', async () => {
    workout = { ...workout, completedAt: '2026-12-08T19:00:00Z',
      exercises: [{ id: 's-bench', exerciseId: 'bench', sets: [] }] }
    backend()
    renderAt('/workouts/w1')

    expect(await screen.findByRole('heading', { name: 'Well done!' })).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Done' })).toHaveAttribute('href', '/')
  })

  it('explains a workout that is not there, without asking twice', async () => {
    const requests = fakeBackend({ 'GET /api/v1/exercises': () => ({ status: 200, body: [] }) })
    renderAt('/workouts/missing')

    expect(await screen.findByRole('alert')).toHaveTextContent('Not Found')
    expect(requests.filter((r) => r.url === '/api/v1/workouts/missing')).toHaveLength(1)
  })

  it('shows why a workout could not be started', async () => {
    fakeBackend({ 'POST /api/v1/workouts': () => ({ status: 409, body: { detail: 'A workout is already running' } }) })
    renderAt('/')
    const user = userEvent.setup()

    await user.click(await screen.findByRole('button', { name: 'Start workout' }))

    const training = screen.getByRole('region', { name: 'Training' })     // the card on Today, not the day's error
    expect(await within(training).findByRole('alert')).toHaveTextContent('A workout is already running')
  })
})
