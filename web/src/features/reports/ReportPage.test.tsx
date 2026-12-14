import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { addDays } from '../../shared/dates'
import { clientDay, MONDAY, URL } from '../../test/clientDay'
import { renderApp } from '../../test/renderApp'
import type { Report } from './types'

const DAYS = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun']

function report(from: string, volumes: number[], part: Partial<Report['summary']> = {}, notes: string[] = []): Report {
  const volumeKg = volumes.reduce((sum, value) => sum + value, 0)
  const trained = volumes.filter((value) => value > 0).length
  return {
    kind: 'WEEKLY', title: 'Weekly report', clientId: 'me', from, to: addDays(from, volumes.length - 1),
    summary: { days: volumes.length, workouts: trained, trainingDays: trained, workingSets: trained * 12, volumeKg,
      daysWithFood: 6, daysOnCalorieTarget: 4, averageKcal: 1880, averageWaterMl: 2150, weightStartKg: 80.4,
      weightEndKg: 80.0, weightChangeKg: -0.4, ...part },
    rows: volumes.map((value, index) => ({ label: `${DAYS[index % 7]} ${index + 1}`, from: addDays(from, index),
      to: addDays(from, index), workouts: value > 0 ? 1 : 0, workingSets: value > 0 ? 12 : 0, volumeKg: value,
      averageKcal: index === 6 ? null : 1880, averageWaterMl: 2150, weightKg: 80 })),
    notes,
  }
}

const THIS_WEEK = report(MONDAY, [5000, 4500, 0, 6000, 0, 5100, 0], {}, ['You trained on 4 of 7 days and logged food on 6 of 7 days.'])
const LAST_WEEK = report(addDays(MONDAY, -7), [5000, 0, 5000, 0, 9074, 0, 0])

const backend = (overrides = {}) => clientDay({
  [URL.target]: () => ({ status: 200, body: { goal: 'CUT', kcal: 2000, proteinG: 150, carbsG: 200, fatG: 60, waterMl: 2500 } }),
  [`GET /api/v1/reports/weekly?date=${addDays(MONDAY, 3)}`]: () => ({ status: 200, body: THIS_WEEK }),
  [`GET /api/v1/reports/weekly?date=${addDays(MONDAY, -1)}`]: () => ({ status: 200, body: LAST_WEEK }),
  ...overrides,
})

// The page never opens a day in the future, so "today" is always this week's Thursday, whatever day the tests run.
// Only the date is set; timers stay real, as user-event and waitFor need them.
beforeEach(() => { vi.setSystemTime(new Date(`${addDays(MONDAY, 3)}T12:00:00`)) })
afterEach(() => { vi.useRealTimers() })

describe('the report', () => {
  it('shows the week’s training against the week before, nutrition, weight, water, the days and the notes', async () => {
    renderApp(`/me/reports?date=${addDays(MONDAY, 3)}`, backend())

    const training = await screen.findByRole('region', { name: 'Training' })
    expect(training).toHaveTextContent('4 workouts · 4 of 7 days')
    expect(training).toHaveTextContent('20.6 t')
    expect(await within(training).findByText('volume · +8% vs last week')).toBeInTheDocument()
    expect(within(training).getByRole('img')).toHaveAccessibleName('Training on Mon 1, Tue 2, Thu 4, Sat 6')

    expect(screen.getByRole('region', { name: 'Avg calories' })).toHaveTextContent('1,88094% of 2,000 target')
    expect(screen.getByRole('region', { name: 'Days on target' })).toHaveTextContent('4 / 6')
    expect(screen.getByRole('region', { name: 'Weight · 7-day avg' })).toHaveTextContent('80 kg−0.4 kg · on track for cut')
    expect(screen.getByRole('region', { name: 'Water' })).toHaveTextContent('2.2 Lavg / day · target 2.5 L')
    expect(within(screen.getByRole('region', { name: 'Days' })).getAllByRole('listitem')).toHaveLength(7)
    expect(screen.getByRole('region', { name: 'Notes' })).toHaveTextContent('You trained on 4 of 7 days')
    expect(screen.getByRole('button', { name: 'Export PDF, coming later' })).toBeDisabled()
  })

  it('goes to the week before and to the month', async () => {
    const month = { ...report('2026-12-01', [20000, 18000, 21000, 9000, 4000]), kind: 'MONTHLY' }
    const { router, requests } = renderApp(`/me/reports?date=${addDays(MONDAY, 3)}`, backend({
      [`GET /api/v1/reports/weekly?date=${addDays(MONDAY, -8)}`]: () => ({ status: 200, body: LAST_WEEK }),
      [`GET /api/v1/reports/monthly?date=${addDays(MONDAY, -1)}`]: () => ({ status: 200, body: month }),
      'GET /api/v1/reports/monthly?date=2026-11-30': () => ({ status: 200, body: month }),
    }))
    const user = userEvent.setup()

    await user.click(await screen.findByRole('button', { name: '‹ Previous week' }))
    await waitFor(() => expect(router.state.location.search).toBe(`?date=${addDays(MONDAY, -1)}`))
    await user.click(screen.getByRole('button', { name: 'Month' }))

    expect(await screen.findByRole('heading', { name: 'December 2026' })).toBeInTheDocument()
    expect(screen.getByRole('region', { name: 'Weeks' })).toBeInTheDocument()
    expect(requests.some((request) => request.url === `/api/v1/reports/monthly?date=${addDays(MONDAY, -1)}`)).toBe(true)
  })

  it('is opened from the profile', async () => {
    renderApp('/me', backend())

    const links = await screen.findAllByRole('link', { name: /^Open Weekly/ })
    expect(links[0].getAttribute('href')).toMatch(/^\/me\/reports\?date=/)
    expect(screen.getByRole('link', { name: /^Open Monthly/ }).getAttribute('href')).toMatch(/^\/me\/reports\?period=monthly&date=/)
  })
})
