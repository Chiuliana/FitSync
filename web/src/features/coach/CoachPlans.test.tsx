import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { createMemoryRouter, RouterProvider } from 'react-router'
import { describe, expect, it } from 'vitest'
import { routes } from '../../app/App'
import { Providers } from '../../app/Providers'
import { addDays, localToday } from '../../shared/dates'
import { fakeBackend, type Handler } from '../../test/fakeBackend'
import { fakeToken } from '../../test/tokens'
import type { Report } from '../reports/types'
import type { CoachLink, PlanTemplate } from './types'

const DAN = 'client-dan'
const TODAY = localToday()
const LINKS: CoachLink[] = [
  { id: 'l1', coachId: 'c1', coachEmail: 'irina@example.com', clientId: DAN, clientEmail: 'dan@example.com',
    status: 'ACTIVE', invitedAt: '2026-11-01T10:00:00Z', respondedAt: '2026-11-02T10:00:00Z', endedAt: null },
]
const EXERCISES = [
  { id: 'ex-bench', name: 'Barbell Bench Press', muscleGroup: 'CHEST', equipment: 'BARBELL', type: 'COMPOUND', weightStepKg: 2.5 },
  { id: 'ex-squat', name: 'Back Squat', muscleGroup: 'LEGS', equipment: 'BARBELL', type: 'COMPOUND', weightStepKg: 2.5 },
]
const TEMPLATE: PlanTemplate = {
  id: 't1', name: 'Strength 2 days', createdAt: '2026-11-01T10:00:00Z',
  weeks: [1, 2].map((number) => ({ id: `w${number}`, number, days: [
    { id: `d${number}a`, name: number === 1 ? 'Push A' : 'Push B', exercises: [
      { id: `pe${number}1`, exerciseId: 'ex-bench', sets: 4, minReps: 6, maxReps: 8 }] },
    { id: `d${number}b`, name: 'Legs', exercises: [{ id: `pe${number}2`, exerciseId: 'ex-squat', sets: 3, minReps: 5, maxReps: 5 }] },
  ] })),
}

function weekReport(date: string, volumeKg: number): Report {
  return {
    kind: 'COACH_CLIENT', title: 'Report', clientId: DAN, from: date, to: addDays(date, 6),
    summary: { days: 7, workouts: 3, trainingDays: 3, workingSets: 36, volumeKg, daysWithFood: 5, daysOnCalorieTarget: 4,
      averageKcal: 2310, averageWaterMl: 2200, weightStartKg: 78.6, weightEndKg: 78.7, weightChangeKg: 0.1 },
    rows: [0, 1, 2, 3, 4, 5, 6].map((day) => ({ label: `Day ${day + 1}`, from: addDays(date, day), to: addDays(date, day),
      workouts: day % 2 === 0 ? 1 : 0, workingSets: 12, volumeKg: day % 2 === 0 ? 5000 : 0, averageKcal: 2310,
      averageWaterMl: 2200, weightKg: 78.7 })),
    notes: ['dan trained on 3 of 7 days.'],
  }
}

/** Eight weeks of reports for the chart, 10 t rising by 1 t a week to 17 t now, and 16 t the day before this week. */
const WEEKS: Record<string, Handler> = Object.fromEntries([
  ...Array.from({ length: 8 }, (_, index) => {
    const date = addDays(TODAY, -7 * (7 - index))
    return [`GET /api/v1/reports/weekly?clientId=${DAN}&date=${date}`, () => ({ status: 200, body: weekReport(date, 10000 + index * 1000) })]
  }),
  [`GET /api/v1/reports/weekly?clientId=${DAN}&date=${addDays(TODAY, -1)}`],
].map(([key, handler]) => [key, handler ?? (() => ({ status: 200, body: weekReport(addDays(TODAY, -7), 16000) }))]))

function renderCoach(path: string, overrides: Record<string, Handler> = {}) {
  localStorage.setItem('fitsync.accessToken', fakeToken({
    sub: 'c1', email: 'irina@example.com', roles: ['COACH'], exp: Math.floor(Date.now() / 1000) + 3600,
  }))
  const requests = fakeBackend({
    'GET /api/v1/coach/clients': () => ({ status: 200, body: LINKS }),
    'GET /api/v1/coach/suggestions': () => ({ status: 200, body: [] }),
    'GET /api/v1/exercises': () => ({ status: 200, body: EXERCISES }),
    'GET /api/v1/coach/templates': () => ({ status: 200, body: [{ id: 't1', name: TEMPLATE.name, createdAt: TEMPLATE.createdAt, weeks: 2 }] }),
    'GET /api/v1/coach/templates/t1': () => ({ status: 200, body: TEMPLATE }),
    [`GET /api/v1/coach/clients/${DAN}/progress`]: () => ({ status: 200, body: { clientId: DAN, bodyWeight: null,
      workoutsLast7Days: 3, recentWorkouts: [], suggestionsToReview: 2 } }),
    ...WEEKS,
    ...overrides,
  })
  const router = createMemoryRouter(routes, { initialEntries: [path] })
  render(<Providers><RouterProvider router={router} /></Providers>)
  return { requests, router }
}

describe('plan templates', () => {
  it('shows a template week by week and assigns an adjusted copy to a client', async () => {
    const { requests } = renderCoach('/coach/templates', {
      'POST /api/v1/coach/templates/t1/assign': () => ({ status: 201, body: {} }),
    })
    const user = userEvent.setup()

    expect(await screen.findByRole('heading', { name: 'Strength 2 days' })).toBeInTheDocument()
    expect(screen.getByText('Template · 2 weeks · up to 2 days a week')).toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Plan templates' })).toHaveAttribute('aria-current', 'page')
    expect(within(screen.getByRole('region', { name: 'Templates' })).getByRole('link', { name: /Strength 2 days/ }))
      .toHaveAttribute('aria-current', 'true')
    const push = screen.getByRole('region', { name: 'Push A' })
    expect(await within(push).findByText('Barbell Bench Press')).toBeInTheDocument()
    expect(push).toHaveTextContent('4 × 6–8')
    expect(screen.getByRole('region', { name: 'Legs' })).toHaveTextContent('3 × 5')
    await user.click(screen.getByRole('button', { name: 'Week 2' }))
    expect(screen.getByRole('region', { name: 'Push B' })).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Week 1' }))

    const panel = screen.getByRole('complementary', { name: 'Assign to client' })
    expect(await within(panel).findByRole('option', { name: 'dan' })).toBeInTheDocument()
    await user.click(within(panel).getByLabelText('Adjust sets and reps for this client'))
    await user.click(screen.getByRole('button', { name: 'More sets of barbell bench press' }))
    expect(screen.getByRole('region', { name: 'Push A' })).toHaveTextContent('5 × 6–8')
    expect(panel).toHaveTextContent('1 exercise changed for this client.')
    await user.click(within(panel).getByRole('button', { name: 'Clone & assign' }))

    expect(await within(panel).findByRole('status')).toHaveTextContent(/^Assigned to dan, starting .* with 1 change\. The template stays as it is\.$/)
    expect(requests.find((request) => request.url === '/api/v1/coach/templates/t1/assign')?.body).toEqual({
      clientId: DAN, startDate: TODAY, changes: [{ planExerciseId: 'pe11', sets: 5, minReps: 6, maxReps: 8 }] })
    expect(screen.getByRole('region', { name: 'Push A' })).toHaveTextContent('4 × 6–8')
  })

  it('builds a new template, copying a week, and opens it once saved', async () => {
    const { requests, router } = renderCoach('/coach/templates/new', {
      'POST /api/v1/coach/templates': () => ({ status: 201, body: { ...TEMPLATE, id: 't2' } }),
      'GET /api/v1/coach/templates/t2': () => ({ status: 200, body: { ...TEMPLATE, id: 't2' } }),
    })
    const user = userEvent.setup()

    await user.click(await screen.findByRole('button', { name: 'Save template' }))
    expect(screen.getByRole('alert')).toHaveTextContent('Give the template a name.')

    await user.type(screen.getByLabelText('Template name'), 'Full body')
    const day = screen.getByRole('region', { name: 'Day 1' })
    await user.clear(within(day).getByLabelText('Day name'))
    await user.type(within(day).getByLabelText('Day name'), 'Full A')
    const full = screen.getByRole('region', { name: 'Full A' })
    await user.click(within(full).getByRole('button', { name: '+ Exercise' }))
    await user.type(within(full).getByLabelText('Search exercises'), 'squat')
    await user.click(within(full).getByRole('button', { name: /Back Squat/ }))
    await user.click(within(full).getByRole('button', { name: 'More sets of back squat' }))
    await user.click(within(full).getByRole('button', { name: 'Fewer highest reps of back squat' }))
    expect(full).toHaveTextContent('4 × 8–11')
    await user.click(screen.getByRole('button', { name: '+ Week' }))
    expect(screen.getByRole('button', { name: 'Week 2' })).toHaveAttribute('aria-pressed', 'true')
    expect(screen.getByRole('region', { name: 'Full A' })).toHaveTextContent('4 × 8–11')
    await user.click(screen.getByRole('button', { name: 'Save template' }))

    await waitFor(() => expect(router.state.location.search).toBe('?id=t2'))
    const day1 = { name: 'Full A', exercises: [{ exerciseId: 'ex-squat', sets: 4, minReps: 8, maxReps: 11 }] }
    expect(requests.find((request) => request.method === 'POST')?.body).toEqual({ name: 'Full body', weeks: [{ days: [day1] }, { days: [day1] }] })
  })

  it('duplicates a template into the builder', async () => {
    renderCoach('/coach/templates/new?from=t1')

    expect(await screen.findByDisplayValue('Copy of Strength 2 days')).toBeInTheDocument()
    expect(screen.getByRole('region', { name: 'Push A' })).toHaveTextContent('4 × 6–8')
    expect(screen.getByRole('button', { name: 'Week 2' })).toBeInTheDocument()
  })
})

describe("a client's progress for the coach", () => {
  it('shows the week in numbers, eight weeks of volume, the days and the notes', async () => {
    const { requests } = renderCoach(`/coach/reports?clientId=${DAN}`, {
      [`GET /api/v1/reports/monthly?clientId=${DAN}&date=${TODAY}`]: () => ({ status: 200, body: weekReport(TODAY, 60000) }),
    })
    const user = userEvent.setup()

    expect(await screen.findByRole('heading', { name: 'dan' })).toBeInTheDocument()
    const summary = await screen.findByRole('region', { name: 'Summary' })
    expect(summary).toHaveTextContent('Workouts33 of 7 days')
    expect(summary).toHaveTextContent('17.0 t')
    expect(await within(summary).findByText('+6% vs last week')).toBeInTheDocument()
    expect(summary).toHaveTextContent('2,3104 of 5 logged days on target')
    expect(await within(summary).findByText('2')).toBeInTheDocument()
    await waitFor(() => expect(within(screen.getByRole('region', { name: 'Weekly volume' })).getByRole('img'))
      .toHaveAccessibleName('Weekly volume over 8 weeks: 10.0 t, 11.0 t, 12.0 t, 13.0 t, 14.0 t, 15.0 t, 16.0 t, 17.0 t'))
    expect(within(screen.getByRole('region', { name: 'Days' })).getAllByRole('listitem')).toHaveLength(7)
    expect(screen.getByText('dan trained on 3 of 7 days.')).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Export PDF, coming later' })).toBeDisabled()

    await user.click(screen.getByRole('button', { name: 'Monthly' }))
    expect(await screen.findByRole('region', { name: 'Weeks' })).toBeInTheDocument()
    expect(requests.some((request) => request.url === `/api/v1/reports/monthly?clientId=${DAN}&date=${TODAY}`)).toBe(true)
  })

  it('comments on one of the client’s sessions (FR-18)', async () => {
    const done = new Date(Date.now() - 2 * 86400000).toISOString()
    let comments: unknown[] = []
    const { requests } = renderCoach(`/coach/reports?clientId=${DAN}`, {
      [`GET /api/v1/coach/clients/${DAN}/progress`]: () => ({ status: 200, body: { clientId: DAN, bodyWeight: null,
        workoutsLast7Days: 1, recentWorkouts: [{ id: 'w7', completedAt: done }], suggestionsToReview: 0 } }),
      [`GET /api/v1/coach/clients/${DAN}/comments`]: () => ({ status: 200, body: comments }),
      [`POST /api/v1/coach/clients/${DAN}/workouts/w7/comments`]: (body) => {
        comments = [{ id: 'c1', workoutId: 'w7', text: (body as { text: string }).text, createdAt: done, coachId: 'c1',
          coachEmail: 'irina@example.com' }]
        return { status: 201, body: comments[0] }
      },
    })
    const user = userEvent.setup()

    const sessions = await screen.findByRole('region', { name: 'Sessions' })
    await user.click(await within(sessions).findByRole('button', { name: 'Comment' }))
    await user.type(within(sessions).getByLabelText('Comment for dan'), 'Lovely tempo.')
    await user.click(within(sessions).getByRole('button', { name: 'Send' }))

    expect(await within(sessions).findByText(/Lovely tempo\./)).toHaveTextContent('Lovely tempo. — you')
    expect(requests.find((request) => request.method === 'POST')?.body).toEqual({ text: 'Lovely tempo.' })
  })

  it('is opened from the clients table', async () => {
    renderCoach('/')

    expect(await screen.findByRole('link', { name: /^dan/ })).toHaveAttribute('href', `/coach/reports?clientId=${DAN}`)
  })
})
