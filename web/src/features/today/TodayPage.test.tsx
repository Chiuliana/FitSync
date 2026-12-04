import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { createMemoryRouter, RouterProvider } from 'react-router'
import { describe, expect, it } from 'vitest'
import { routes } from '../../app/App'
import { Providers } from '../../app/Providers'
import { BENCH, clientDay, dashboard, NO_PLAN, NO_PROFILE, NO_TARGET, URL, week, weights } from '../../test/clientDay'
import { fakeBackend, type Handler } from '../../test/fakeBackend'
import { clientToken } from '../../test/tokens'

function renderToday(handlers: Record<string, Handler>) {
  localStorage.setItem('fitsync.accessToken', clientToken())
  const requests = fakeBackend(handlers)
  const router = createMemoryRouter(routes, { initialEntries: ['/'] })
  render(
    <Providers>
      <RouterProvider router={router} />
    </Providers>,
  )
  return { requests, router }
}

describe('Today', () => {
  it('shows the day as the design does: week, next plan day with its suggestion, calories, water and weight',
    async () => {
      renderToday(clientDay())

      expect(await screen.findByRole('heading', { name: 'ana' })).toBeInTheDocument()
      expect(await screen.findByRole('link', { name: 'Notifications, 2 unread' })).toHaveAttribute('href', '/notifications')

      // The week from the weekly report; the goal is the plan's days this week.
      const thisWeek = await screen.findByRole('region', { name: 'Weekly goal' })
      expect(within(thisWeek).getByText('1 / 3 workouts')).toBeInTheDocument()
      expect(within(thisWeek).getAllByRole('listitem')).toHaveLength(7)
      expect(within(thisWeek).getByText(/Mon/).closest('li')).toHaveTextContent('1 workout')

      // One workout done this week, so the plan's day 2 is next, with the bench press suggestion.
      const training = screen.getByRole('region', { name: 'Training' })
      expect(within(training).getByText('Up next · Week 1, Day 2')).toBeInTheDocument()
      expect(within(training).getByText('Push Day A')).toBeInTheDocument()
      expect(within(training).getByText('1 exercise')).toBeInTheDocument()
      expect(await within(training).findByText('↑ Barbell Bench Press 82.5 kg suggested')).toBeInTheDocument()
      expect(within(training).getByRole('button', { name: 'Start workout' })).toBeInTheDocument()

      const calories = screen.getByRole('region', { name: 'Calories' })
      expect(within(calories).getByRole('img', { name: '1650 of 2000 kcal eaten' })).toBeInTheDocument()
      expect(within(calories).getByText('350')).toBeInTheDocument()
      expect(within(calories).getByText('kcal left')).toBeInTheDocument()
      expect(await within(calories).findByText('120 / 150 g')).toBeInTheDocument()
      expect(within(calories).getByRole('progressbar', { name: 'Protein' })).toHaveAttribute('aria-valuenow', '120')
      expect(within(calories).getByText('150 / 200 g')).toBeInTheDocument()

      const water = screen.getByRole('region', { name: 'Water' })
      expect(within(water).getByText('/ 2.5 L', { exact: false })).toBeInTheDocument()
      expect(within(water).getByRole('progressbar', { name: 'Water' })).toHaveAttribute('aria-valuenow', '1250')

      const weight = screen.getByRole('link', { name: /Weight · 7-day avg/ })
      expect(weight).toHaveTextContent('80.4 kg')
      expect(weight).toHaveAttribute('href', '/body')
      expect(await within(weight).findByTestId('sparkline')).toBeInTheDocument()
    })

  it('gives a new client a complete but empty day: no plan, no target, no weight', async () => {
    renderToday(clientDay({
      [URL.dashboard]: () => ({
        status: 200,
        body: dashboard({
          goal: null,
          nutrition: { kcal: 0, proteinG: 0, carbsG: 0, fatG: 0, targetKcal: null, remainingKcal: null, waterMl: 0,
            targetWaterMl: null },
          weight: null,
        }),
      }),
      [URL.week]: () => ({ status: 200, body: week([]) }),
      [URL.plan]: NO_PLAN,
      [URL.target]: NO_TARGET,
      [URL.notifications]: () => ({ status: 200, body: [] }),
      [URL.weights(30)]: () => ({ status: 200, body: weights(30, {}) }),
    }))

    expect(await screen.findByRole('region', { name: 'This week' })).toHaveTextContent('0 workouts')
    expect(await screen.findByText('Free workout')).toBeInTheDocument()
    expect(screen.getByText('No plan from a coach yet')).toBeInTheDocument()
    expect(await screen.findByText('kcal eaten')).toBeInTheDocument()
    expect(screen.getAllByText('0 g')).toHaveLength(2)
    expect(screen.queryByRole('progressbar')).not.toBeInTheDocument()
    expect(screen.getByRole('link', { name: /Weigh in/ })).toHaveAttribute('href', '/body')
    expect(screen.getByRole('link', { name: 'Notifications' })).toBeInTheDocument()
  })

  it('says how far over the calorie target the client went, and what was done today', async () => {
    const over = dashboard({ training: { workouts: 1, workingSets: 12, volumeKg: 3500 } })
    over.nutrition = { ...over.nutrition, kcal: 2120, remainingKcal: -120 }
    renderToday(clientDay({
      [URL.dashboard]: () => ({ status: 200, body: over }),
      [URL.plan]: NO_PLAN,
    }))

    expect(await screen.findByText('120')).toBeInTheDocument()
    expect(screen.getByText('kcal over')).toBeInTheDocument()
    expect(screen.getByText('✓ 1 done today · 12 sets')).toBeInTheDocument()
  })

  it('accepts a coach’s invitation, and reads the plan again', async () => {
    let invitations = [{ id: 'l1', coachId: 'c1', coachEmail: 'irina@example.com', clientId: 'me',
      clientEmail: 'ana@example.com', status: 'PENDING', invitedAt: '', respondedAt: null }]
    const { requests } = renderToday(clientDay({
      [URL.coaches]: () => ({ status: 200, body: invitations }),
      [URL.plan]: NO_PLAN,
      'POST /api/v1/me/coaches/l1/accept': () => {
        invitations = [{ ...invitations[0], status: 'ACTIVE' }]
        return { status: 200, body: invitations[0] }
      },
    }))

    const card = await screen.findByRole('region', { name: 'Coach invitation' })
    expect(card).toHaveTextContent('irina (irina@example.com) wants to coach you')
    await userEvent.click(within(card).getByRole('button', { name: 'Accept' }))

    await waitFor(() => expect(screen.queryByRole('region', { name: 'Coach invitation' })).not.toBeInTheDocument())
    expect(requests.filter((request) => `${request.method} ${request.url}` === URL.plan).length)
      .toBeGreaterThanOrEqual(2)
  })

  it('declines a coach’s invitation', async () => {
    const { requests } = renderToday(clientDay({
      [URL.coaches]: () => ({ status: 200, body: [{ id: 'l1', coachId: 'c1', coachEmail: 'irina@example.com',
        clientId: 'me', clientEmail: 'ana@example.com', status: 'PENDING', invitedAt: '', respondedAt: null }] }),
      'POST /api/v1/me/coaches/l1/decline': () => ({ status: 200, body: {} }),
    }))

    await userEvent.click(await screen.findByRole('button', { name: 'Decline' }))

    expect(requests.some((request) => request.url === '/api/v1/me/coaches/l1/decline')).toBe(true)
  })

  it('opens the profile from the avatar', async () => {
    const { router } = renderToday(clientDay())

    await userEvent.click(await screen.findByRole('link', { name: 'Profile' }))

    expect(router.state.location.pathname).toBe('/me')
  })

  it('asks a client without a profile to finish setting up', async () => {
    renderToday(clientDay({ [URL.profile]: NO_PROFILE }))

    expect(await screen.findByRole('link', { name: /Finish setting up/ })).toHaveAttribute('href', '/onboarding')
  })

  it('starts the plan day with its exercises, even when the day could not be read', async () => {
    const started = { id: 'w1', startedAt: '', completedAt: null, notes: 'Push Day A', exercises: [], canUndo: false,
      canRedo: false }
    const { requests, router } = renderToday(clientDay({
      [URL.dashboard]: () => ({ status: 500, body: { detail: 'Something went wrong' } }),
      'POST /api/v1/workouts': () => ({ status: 201, body: started }),
      'POST /api/v1/workouts/w1/exercises': () => ({ status: 201, body: started }),
    }))

    // A server error is asked once more (retryOnce), so the message comes after the second answer.
    expect(await screen.findByRole('alert', {}, { timeout: 3000 })).toHaveTextContent('Something went wrong')
    await userEvent.click(screen.getByRole('button', { name: 'Start workout' }))

    await waitFor(() => expect(router.state.location.pathname).toBe('/workouts/w1'))
    expect(requests.find((request) => request.url === '/api/v1/workouts')?.body).toEqual({ notes: 'Push Day A' })
    expect(requests.find((request) => request.url === '/api/v1/workouts/w1/exercises')?.body).toEqual({ exerciseId: BENCH })
  })
})
