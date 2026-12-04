import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { createMemoryRouter, RouterProvider } from 'react-router'
import { describe, expect, it } from 'vitest'
import { routes } from '../../app/App'
import { Providers } from '../../app/Providers'
import { addDays } from '../../shared/dates'
import { BENCH, clientDay, dashboard, MONDAY, TODAY } from '../../test/clientDay'
import { fakeBackend, type Handler } from '../../test/fakeBackend'
import { clientToken } from '../../test/tokens'
import type { Workout } from './types'

/** FR-08: the client sees which workouts, exercises and sets they did, and Today shows any past day of the week. */

const at = (day: string, hour: number) => {
  const [year, month, date] = day.split('-').map(Number)
  return new Date(year, month - 1, date, hour, 0).toISOString()
}

function workout(id: string, day: string, notes: string): Workout {
  return {
    id, notes, startedAt: at(day, 9), completedAt: at(day, 10), canUndo: false, canRedo: false,
    exercises: [{ id: `${id}-1`, exerciseId: BENCH, sets: [
      { id: `${id}-w`, reps: 10, weightKg: 40, rpe: null, warmup: true },
      { id: `${id}-a`, reps: 8, weightKg: 80, rpe: 8, warmup: false },
      { id: `${id}-b`, reps: 7, weightKg: 80, rpe: 9, warmup: false },
    ] }],
  }
}

const HISTORY = 'GET /api/v1/workouts?days=90'

function renderAt(path: string, handlers: Record<string, Handler>) {
  localStorage.setItem('fitsync.accessToken', clientToken())
  const requests = fakeBackend(handlers)
  const router = createMemoryRouter(routes, { initialEntries: [path] })
  render(<Providers><RouterProvider router={router} /></Providers>)
  return { requests, router }
}

describe('workout history', () => {
  it('lists the workouts by day and opens one with every exercise and set', async () => {
    const pushDay = workout('w1', TODAY, 'Push Day A')
    renderAt('/train/history', clientDay({
      [HISTORY]: () => ({ status: 200, body: [pushDay, workout('w0', addDays(TODAY, -3), 'Pull Day')] }),
      'GET /api/v1/workouts/w1': () => ({ status: 200, body: pushDay }),
      'GET /api/v1/me/session-comments': () => ({ status: 200, body: [
        { id: 'c1', workoutId: 'w1', text: 'Great bar path today.', createdAt: at(TODAY, 12), coachEmail: 'maria@example.com' },
        { id: 'c0', workoutId: 'w0', text: 'Not this one.', createdAt: at(TODAY, 12), coachEmail: 'maria@example.com' },
      ] }),
    }))

    const sections = await screen.findAllByRole('region')
    expect(sections).toHaveLength(2)                                              // two days, newest first
    const first = within(sections[0]).getByRole('link', { name: /Push Day A/ })
    expect(first).toHaveTextContent('Barbell Bench Press')
    expect(first).toHaveTextContent('2 sets · 1,200 kg')                         // the warm-up does not count

    await userEvent.click(first)

    const sets = await screen.findByRole('list', { name: 'Barbell Bench Press sets' })
    expect(within(sets).getAllByRole('listitem').map((item) => item.textContent)).toEqual([
      'Warm-up40 kg × 10', 'Set 180 kg × 8RPE 8', 'Set 280 kg × 7RPE 9',
    ])
    expect(screen.getByRole('link', { name: /Barbell Bench Press/ })).toHaveAttribute('href', `/exercises/${BENCH}/history`)
    const fromCoach = await screen.findByRole('region', { name: 'From your coach' })   // FR-18
    expect(fromCoach).toHaveTextContent('Great bar path today.— maria')
    expect(fromCoach).not.toHaveTextContent('Not this one.')
  })

  it('says so when there is nothing yet', async () => {
    renderAt('/train/history', clientDay({ [HISTORY]: () => ({ status: 200, body: [] }) }))

    expect(await screen.findByText('No completed workouts in the last 90 days yet.')).toBeInTheDocument()
  })
})

describe('Today', () => {
  it('logs a glass of water with one tap', async () => {
    const { requests } = renderAt('/', clientDay({
      'POST /api/v1/water': () => ({ status: 201, body: { date: TODAY, ml: 250 } }),
    }))

    await userEvent.click(await screen.findByRole('button', { name: '+250 ml' }))

    expect(requests.find((request) => request.url === '/api/v1/water')?.body).toEqual({ date: TODAY, ml: 250 })
  })

  it.skipIf(MONDAY === TODAY)('shows a past day of the week with its workouts, and goes back to today', async () => {
    const { requests } = renderAt('/', clientDay({
      [`GET /api/v1/dashboard?date=${MONDAY}`]: () => ({ status: 200, body: dashboard({ date: MONDAY }) }),
      [HISTORY]: () => ({ status: 200, body: [workout('w1', MONDAY, 'Push Day A')] }),
    }))
    const strip = await screen.findByRole('region', { name: 'Weekly goal' })

    await userEvent.click(within(strip).getAllByRole('button')[0])               // Monday

    expect(await screen.findByRole('link', { name: /Push Day A/ })).toHaveAttribute('href', '/workouts/w1')
    expect(requests.some((request) => request.url === `/api/v1/dashboard?date=${MONDAY}`)).toBe(true)
    expect(within(strip).getAllByRole('button')[0]).toHaveAttribute('aria-pressed', 'true')

    await userEvent.click(screen.getByRole('button', { name: 'Back to today' }))
    expect(await screen.findByRole('region', { name: 'Training' })).toBeInTheDocument()
  })

  it('does not let a day still to come be pressed', async () => {
    renderAt('/', clientDay())
    const strip = await screen.findByRole('region', { name: 'Weekly goal' })

    const sunday = within(strip).getAllByRole('button')[6]
    if (addDays(MONDAY, 6) > TODAY) {
      expect(sunday).toBeDisabled()
    } else {
      expect(sunday).toBeEnabled()
    }
  })
})
