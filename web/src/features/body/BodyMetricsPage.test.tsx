import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { createMemoryRouter, RouterProvider } from 'react-router'
import { describe, expect, it } from 'vitest'
import { routes } from '../../app/App'
import { Providers } from '../../app/Providers'
import { addDays, shortDay } from '../../shared/dates'
import { clientDay, dashboard, TODAY, URL, weights } from '../../test/clientDay'
import { fakeBackend, type Handler } from '../../test/fakeBackend'
import { clientToken } from '../../test/tokens'

function renderAt(path: string, handlers: Record<string, Handler>) {
  localStorage.setItem('fitsync.accessToken', clientToken())
  const requests = fakeBackend(handlers)
  const router = createMemoryRouter(routes, { initialEntries: [path] })
  render(
    <Providers>
      <RouterProvider router={router} />
    </Providers>,
  )
  return { requests, router }
}

describe('Body metrics', () => {
  it('shows the 7-day average, its change over the period, who may see it, and the chart', async () => {
    renderAt('/body', clientDay())

    expect(await screen.findByRole('heading', { name: 'Body metrics' })).toBeInTheDocument()
    expect(await screen.findByText('Coach only')).toBeInTheDocument()
    expect(await screen.findByText('80.4')).toBeInTheDocument()
    expect(screen.getByText(`Last ${shortDay(addDays(TODAY, -1))} 80 kg`)).toBeInTheDocument()
    expect(await screen.findByText('-0.6 kg / 30 days')).toBeInTheDocument()                 // 81 → 80.4

    const chart = screen.getByRole('region', { name: 'Weight chart' })
    expect(within(chart).getByRole('button', { name: '30D' })).toHaveAttribute('aria-pressed', 'true')
    expect(within(chart).getByRole('img', { name: /2 weigh-ins, between 79\.5 and 81\.5 kg/ })).toBeInTheDocument()
    expect(within(chart).getByTestId('average-line')).toHaveAttribute('d', expect.stringMatching(/^M .* M /))
    expect(within(chart).queryByTestId('today-dot')).not.toBeInTheDocument()                // no weigh-in today
    expect(screen.getByRole('link', { name: 'Back' })).toHaveAttribute('href', '/')
  })

  it('switches the period, and marks today’s weigh-in', async () => {
    const { requests } = renderAt('/body', clientDay({
      [URL.dashboard]: () => ({ status: 200, body: dashboard({ weight: { date: TODAY, kg: 79.6, average7dKg: 79.9 } }) }),
      [URL.weights(7)]: () => ({ status: 200, body: weights(7, { 0: [80.2, 80.2], 6: [79.6, 79.9] }) }),
    }))

    await userEvent.click(await screen.findByRole('button', { name: '7D' }))

    expect(requests.some((request) => `${request.method} ${request.url}` === URL.weights(7))).toBe(true)
    expect(await screen.findByText('-0.3 kg / 7 days')).toBeInTheDocument()
    expect(screen.getByText('Today 79.6 kg')).toBeInTheDocument()
    expect(screen.getByTestId('today-dot')).toBeInTheDocument()
  })

  it('logs today’s weight from the latest one, compared with yesterday, and goes back to the chart', async () => {
    const { requests, router } = renderAt('/body', clientDay({
      'POST /api/v1/body-weight': () => ({ status: 200, body: {} }),
    }))

    await userEvent.click(await screen.findByRole('link', { name: 'Log weight' }))
    expect(await screen.findByRole('heading', { name: 'Log weight' })).toBeInTheDocument()
    expect(screen.queryByRole('navigation', { name: 'Main' })).not.toBeInTheDocument()     // a full-screen task
    expect(screen.getByRole('status', { name: 'Weight' })).toHaveTextContent('80.0')
    expect(await screen.findByText('0.0 kg vs yesterday')).toBeInTheDocument()
    expect(await screen.findByText('Weight visible to: Coach only')).toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: 'Decrease weight' }))
    await userEvent.click(screen.getByRole('button', { name: 'Decrease weight' }))
    expect(screen.getByText('-0.2 kg vs yesterday')).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Save' }))

    expect(await screen.findByRole('heading', { name: 'Body metrics' })).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/body')
    expect(requests.find((request) => request.method === 'POST')?.body).toEqual({ date: TODAY, kg: 79.8 })
    expect(requests.filter((request) => `${request.method} ${request.url}` === URL.dashboard).length)
      .toBeGreaterThanOrEqual(2)                                                             // read again
  })

  it('saves measurements with the weight, and shows each part’s latest value and change (FR-14)', async () => {
    let saved: unknown[] = [{ date: addDays(TODAY, -7), waistCm: 84, chestCm: 98, armCm: null, thighCm: null }]
    const { requests } = renderAt('/body/log', clientDay({
      'POST /api/v1/body-weight': () => ({ status: 200, body: {} }),
      'POST /api/v1/body-measurements': (body) => {
        saved = [{ waistCm: null, chestCm: null, armCm: null, thighCm: null, ...(body as object) }, ...saved]
        return { status: 200, body: saved[0] }
      },
      'GET /api/v1/body-measurements': () => ({ status: 200, body: saved }),
    }))

    await userEvent.type(await screen.findByLabelText('Waist'), '82.5')
    await userEvent.type(screen.getByLabelText('Arm'), '33')
    await userEvent.click(screen.getByRole('button', { name: 'Save' }))

    const latest = await screen.findByRole('list', { name: 'Latest measurements' })
    expect(requests.find((request) => request.url === '/api/v1/body-measurements' && request.method === 'POST')?.body)
      .toEqual({ date: TODAY, waistCm: 82.5, armCm: 33 })
    const items = within(latest).getAllByRole('listitem')
    expect(items[0]).toHaveTextContent('Waist82.5 cm−1.5')
    expect(items[1]).toHaveTextContent('Chest98 cm')
    expect(items[2]).toHaveTextContent('Arm33 cm')
  })

  it('stays on the screen with the reason when the weight is refused, and closes back to the chart', async () => {
    const { router } = renderAt('/body/log', clientDay({
      [URL.dashboard]: () => ({ status: 200, body: dashboard({ weight: null }) }),
      [URL.weights(30)]: () => ({ status: 200, body: weights(30, {}) }),
      'POST /api/v1/body-weight': () => ({ status: 400, body: { detail: 'Weight must be between 20 and 400 kg' } }),
    }))

    expect(await screen.findByRole('status', { name: 'Weight' })).toHaveTextContent('70.0')  // never weighed in
    expect(screen.queryByText(/vs /)).not.toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Save' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Weight must be between 20 and 400 kg')
    expect(router.state.location.pathname).toBe('/body/log')
    await userEvent.click(screen.getByRole('link', { name: 'Close' }))
    expect(router.state.location.pathname).toBe('/body')
  })
})
