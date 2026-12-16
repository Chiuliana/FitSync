import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { createMemoryRouter, RouterProvider } from 'react-router'
import { describe, expect, it } from 'vitest'
import { routes } from '../../app/App'
import { Providers } from '../../app/Providers'
import { fakeBackend, type Handler } from '../../test/fakeBackend'
import { fakeToken } from '../../test/tokens'
import type { ClientSuggestion, CoachLink } from './types'

const DAN = 'client-dan'
const NOW = new Date()
const YESTERDAY = new Date(NOW.getTime() - 24 * 3600 * 1000).toISOString()

function link(part: Partial<CoachLink>): CoachLink {
  return { id: 'l1', coachId: 'c1', coachEmail: 'irina@example.com', clientId: DAN, clientEmail: 'dan@example.com',
    status: 'ACTIVE', invitedAt: YESTERDAY, respondedAt: NOW.toISOString(), endedAt: null, ...part }
}

function suggestion(part: Partial<ClientSuggestion>): ClientSuggestion {
  return { id: 's1', clientId: DAN, clientEmail: 'dan@example.com', exerciseId: 'ex-bench',
    exerciseName: 'Barbell Bench Press', proposedWeightKg: 82.5, proposedReps: 6, reason: 'INCREASE',
    status: 'PROPOSED', weightKg: 82.5, targetReps: 6, ...part }
}

const LINKS = [
  link({}),
  link({ id: 'l2', clientId: 'client-radu', clientEmail: 'radu@example.com', status: 'PENDING', respondedAt: null }),
  link({ id: 'l3', clientId: 'client-eva', clientEmail: 'eva@example.com', status: 'DECLINED' }),
  link({ id: 'l5', clientId: 'client-ion', clientEmail: 'ion@example.com', status: 'ENDED', endedAt: YESTERDAY }),
]

const QUEUE = [
  suggestion({}),
  suggestion({ id: 's2', exerciseId: 'ex-squat', exerciseName: 'Back Squat', proposedWeightKg: 120, proposedReps: 5,
    reason: 'HOLD' }),
]

function coachBackend(overrides: Record<string, Handler> = {}) {
  return fakeBackend({
    'GET /api/v1/coach/clients': () => ({ status: 200, body: LINKS }),
    'GET /api/v1/coach/suggestions': () => ({ status: 200, body: QUEUE }),
    [`GET /api/v1/coach/clients/${DAN}/progress`]: () => ({ status: 200, body: { clientId: DAN,
      bodyWeight: { date: '2026-12-29', kg: 80, average7dKg: 80.4 }, workoutsLast7Days: 3,
      recentWorkouts: [{ id: 'w1', completedAt: YESTERDAY }], suggestionsToReview: 2 } }),
    'GET /api/v1/exercises': () => ({ status: 200, body: [{ id: 'ex-bench', name: 'Barbell Bench Press',
      muscleGroup: 'CHEST', equipment: 'BARBELL', type: 'STRENGTH', weightStepKg: 2.5 }] }),
    ...overrides,
  })
}

function renderCoach(overrides: Record<string, Handler> = {}) {
  localStorage.setItem('fitsync.accessToken', fakeToken({
    sub: 'c1', email: 'irina@example.com', roles: ['COACH'], exp: Math.floor(Date.now() / 1000) + 3600,
  }))
  const requests = coachBackend(overrides)
  render(
    <Providers>
      <RouterProvider router={createMemoryRouter(routes, { initialEntries: ['/'] })} />
    </Providers>,
  )
  return requests
}

/** A review answers with the suggestion as the backend stored it. */
function reviewed(part: Partial<ClientSuggestion>): Handler {
  return () => ({ status: 200, body: suggestion(part) })
}

describe('the coach’s clients and suggestions', () => {
  it('shows the four numbers, the queue and the clients with their progress', async () => {
    renderCoach()

    expect(await screen.findByRole('heading', { name: /, irina$/ })).toBeInTheDocument()
    const summary = screen.getByRole('region', { name: 'Summary' })
    expect(await within(summary).findByText('Pending suggestions')).toBeInTheDocument()
    expect(within(summary).getByText('+1 this month')).toBeInTheDocument()
    expect(await within(summary).findByText('3')).toBeInTheDocument()                     // workouts, last 7 days

    const queue = await screen.findByRole('region', { name: 'Progression suggestions' })
    expect(within(queue).getAllByRole('listitem')).toHaveLength(2)
    expect(within(queue).getByText('dan · Barbell Bench Press')).toBeInTheDocument()
    expect(within(queue).getByText('Next: 82.5 kg × 6')).toBeInTheDocument()
    expect(within(queue).getByText('Increase')).toBeInTheDocument()
    expect(within(queue).getByText('Hold')).toBeInTheDocument()

    const clients = screen.getByRole('region', { name: 'Clients' })
    const dan = within(clients).getByText('dan').closest('tr')!
    expect(await within(dan).findByText('Yesterday')).toBeInTheDocument()
    expect(within(dan).getByText('3 workouts')).toBeInTheDocument()
    expect(within(dan).getByText('80.4 kg')).toBeInTheDocument()
    expect(within(within(clients).getByText('radu').closest('tr')!).getByText('Invited · waiting for an answer'))
      .toBeInTheDocument()
    expect(within(clients).queryByText('eva')).not.toBeInTheDocument()                   // declined
    expect(within(clients).queryByText('ion')).not.toBeInTheDocument()                   // ended
    expect(screen.getByText('1 client')).toBeInTheDocument()                             // the sidebar card
  })

  it('approves a suggestion, and the row keeps the decision', async () => {
    const requests = renderCoach({
      [`PUT /api/v1/clients/${DAN}/suggestions/s1`]: reviewed({ status: 'APPROVED' }),
    })

    const queue = await screen.findByRole('region', { name: 'Progression suggestions' })
    const bench = within(queue).getByText('dan · Barbell Bench Press').closest('li')!
    await userEvent.click(within(bench).getByRole('button', { name: 'Approve' }))

    expect(await within(bench).findByText('Approved')).toBeInTheDocument()
    expect(within(bench).queryByRole('button', { name: 'Approve' })).not.toBeInTheDocument()
    expect(requests.find((request) => request.method === 'PUT')?.body).toEqual({ decision: 'APPROVE' })
  })

  it('modifies a suggestion with the exercise’s weight step, and blocks another', async () => {
    const requests = renderCoach({
      [`PUT /api/v1/clients/${DAN}/suggestions/s1`]: reviewed({ status: 'MODIFIED', weightKg: 85, targetReps: 5 }),
      [`PUT /api/v1/clients/${DAN}/suggestions/s2`]: reviewed({ id: 's2', exerciseId: 'ex-squat',
        exerciseName: 'Back Squat', reason: 'HOLD', status: 'BLOCKED', weightKg: null, targetReps: null }),
    })
    const user = userEvent.setup()

    const queue = await screen.findByRole('region', { name: 'Progression suggestions' })
    const bench = within(queue).getByText('dan · Barbell Bench Press').closest('li')!
    await user.click(within(bench).getByRole('button', { name: 'Modify' }))
    await user.click(within(bench).getByRole('button', { name: 'More weight' }))          // 82.5 + 2.5
    await user.click(within(bench).getByRole('button', { name: 'Fewer reps' }))
    expect(within(bench).getByRole('status', { name: 'Weight' })).toHaveTextContent('85 kg')
    await user.click(within(bench).getByRole('button', { name: 'Save change' }))

    expect(await within(bench).findByText('Modified')).toBeInTheDocument()
    expect(within(bench).getByText('Coach set 85 kg × 5')).toBeInTheDocument()
    expect(requests.find((request) => request.url.endsWith('/s1'))?.body)
      .toEqual({ decision: 'MODIFY', weightKg: 85, targetReps: 5 })

    const squat = within(queue).getByText('dan · Back Squat').closest('li')!
    await user.click(within(squat).getByRole('button', { name: 'Block suggestion' }))
    expect(await within(squat).findByText('Blocked')).toBeInTheDocument()
    expect(requests.find((request) => request.url.endsWith('/s2'))?.body).toEqual({ decision: 'BLOCK' })
  })

  it('invites a client by email, and says why when the backend refuses', async () => {
    let answer = { status: 404, body: { detail: 'No client is registered with this email',
      code: 'coaching.client.not-found' } as unknown }
    const requests = renderCoach({ 'POST /api/v1/coach/clients': () => answer })
    const user = userEvent.setup()

    await user.click(await screen.findByRole('button', { name: 'Invite client' }))
    await user.type(screen.getByLabelText('Client’s email'), 'nobody@example.com')
    await user.click(screen.getByRole('button', { name: 'Send invitation' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('No client is registered with this email')

    answer = { status: 201, body: link({ id: 'l4', clientEmail: 'ana@example.com', status: 'PENDING' }) }
    await user.clear(screen.getByLabelText('Client’s email'))
    await user.type(screen.getByLabelText('Client’s email'), 'ana@example.com')
    await user.click(screen.getByRole('button', { name: 'Send invitation' }))

    expect(requests.filter((request) => request.method === 'POST').at(-1)?.body).toEqual({ email: 'ana@example.com' })
    expect(await screen.findByRole('button', { name: 'Invite client' })).toHaveAttribute('aria-expanded', 'false')
    expect(requests.filter((request) => request.url === '/api/v1/coach/clients' && request.method === 'GET').length)
      .toBeGreaterThanOrEqual(2)                                                                 // read again
  })

  it('ends the coaching of a client after a confirmation', async () => {
    let links = LINKS
    const requests = renderCoach({
      'GET /api/v1/coach/clients': () => ({ status: 200, body: links }),
      'POST /api/v1/coach-links/l1/end': () => {
        links = LINKS.map((each) => (each.id === 'l1' ? link({ status: 'ENDED', endedAt: NOW.toISOString() }) : each))
        return { status: 200, body: links[0] }
      },
    })
    const user = userEvent.setup()
    const clients = await screen.findByRole('region', { name: 'Clients' })

    await user.click(within(clients).getByRole('button', { name: 'End coaching with dan' }))
    const dialog = screen.getByRole('alertdialog', { name: 'End coaching with dan?' })
    expect(requests.some((request) => request.method === 'POST')).toBe(false)                    // not yet
    await user.click(within(dialog).getByRole('button', { name: 'End coaching' }))

    await waitFor(() => expect(within(clients).queryByText('dan')).not.toBeInTheDocument())
    expect(screen.queryByRole('alertdialog')).not.toBeInTheDocument()
  })

  it('finds a client by email, and has a place to start without any', async () => {
    renderCoach()
    const clients = await screen.findByRole('region', { name: 'Clients' })

    await userEvent.type(screen.getByRole('searchbox', { name: 'Search clients' }), 'RADU')
    expect(within(clients).getByText('radu')).toBeInTheDocument()
    expect(within(clients).queryByText('dan')).not.toBeInTheDocument()

    await userEvent.clear(screen.getByRole('searchbox', { name: 'Search clients' }))
    await userEvent.type(screen.getByRole('searchbox', { name: 'Search clients' }), 'zzz')
    expect(within(clients).getByText('No clients yet. Invite one by email.')).toBeInTheDocument()
  })
})
