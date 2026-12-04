import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { addDays } from '../../shared/dates'
import { clientDay, dashboard, NO_PROFILE, NO_TARGET, PROFILE, TODAY, URL } from '../../test/clientDay'
import { renderApp } from '../../test/renderApp'
import { clientToken } from '../../test/tokens'

describe('creating an account', () => {
  it('registers a client, signs in and continues to the profile setup', async () => {
    const token = clientToken()
    const { requests, router } = renderApp('/register', {
      'POST /api/v1/auth/register': () => ({ status: 201, body: { userId: 'u1', email: 'ana@example.com', role: 'CLIENT' } }),
      'POST /api/v1/auth/login': () => ({ status: 200, body: { accessToken: token } }),
      ...clientDay({ [URL.profile]: NO_PROFILE, [URL.target]: NO_TARGET }),
    }, null)
    const user = userEvent.setup()

    expect(screen.getByText('Step 1 of 3')).toBeInTheDocument()
    await user.type(screen.getByLabelText('Email'), 'ana@example.com')
    await user.type(screen.getByLabelText('Password'), 'short')
    expect(screen.getByRole('img', { name: 'Password strength: too short' })).toBeInTheDocument()
    await user.type(screen.getByLabelText('Password'), '-Gym26')
    expect(screen.getByRole('img', { name: 'Password strength: strong' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Create account' })).toBeDisabled()          // consent first
    await user.click(screen.getByRole('checkbox'))
    await user.click(screen.getByRole('button', { name: 'Create account' }))

    expect(await screen.findByRole('heading', { name: /Tell us about/ })).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/onboarding')
    expect(requests[0].body).toEqual({ email: 'ana@example.com', password: 'short-Gym26', role: 'CLIENT' })
  })

  it('registers a coach without the client steps, and shows the backend’s refusal', async () => {
    const { requests } = renderApp('/register', {
      'POST /api/v1/auth/register': () => ({ status: 400, body: { detail: 'This email is already registered',
        code: 'identity.email.taken' } }),
    }, null)
    const user = userEvent.setup()

    await user.click(screen.getByRole('button', { name: /Coach/ }))
    expect(screen.queryByText('Step 1 of 3')).not.toBeInTheDocument()
    await user.type(screen.getByLabelText('Email'), 'maria@example.com')
    await user.type(screen.getByLabelText('Password'), 'coach-2026')
    await user.click(screen.getByRole('checkbox'))
    await user.click(screen.getByRole('button', { name: 'Create account' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('This email is already registered')
    expect(requests[0].body).toMatchObject({ role: 'COACH' })
  })
})

describe('the profile setup', () => {
  it('saves the body data, today’s weight, the goal and the target, then opens Today', async () => {
    const { requests, router } = renderApp('/onboarding', clientDay({
      [URL.profile]: NO_PROFILE, [URL.target]: NO_TARGET, [URL.dashboard]: () => ({ status: 200,
        body: dashboard({ weight: null }) }),
      'PUT /api/v1/me/profile': () => ({ status: 200, body: PROFILE }),
      'POST /api/v1/body-weight': () => ({ status: 201, body: {} }),
      'PUT /api/v1/nutrition/target': () => ({ status: 200, body: {} }),
    }))
    const user = userEvent.setup()

    expect(await screen.findByRole('img', { name: 'Step 2 of 3' })).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Male' }))
    await user.click(screen.getByRole('button', { name: 'Increase height' }))           // 170 → 171
    await user.click(screen.getByRole('button', { name: 'Increase weight' }))           // 70.0 → 70.5
    const formulas = screen.getByRole('group', { name: 'Calorie formula' })
    expect(within(formulas).getByRole('button', { name: /Mifflin/ })).toHaveTextContent('1,629 kcal')
    await user.click(within(formulas).getByRole('button', { name: /Katch/ }))
    expect(screen.getByRole('status', { name: 'Body fat' })).toHaveTextContent('20%')
    await user.click(screen.getByRole('button', { name: 'Next · choose goal' }))

    expect(screen.getByRole('img', { name: 'Step 3 of 3' })).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: /Build muscle/ }))
    await user.click(screen.getByRole('button', { name: 'Active' }))
    await user.click(screen.getByRole('button', { name: 'Finish' }))

    await waitFor(() => expect(router.state.location.pathname).toBe('/'))
    const sent = requests.filter((request) => request.method !== 'GET')
    expect(sent.map((request) => `${request.method} ${request.url}`)).toEqual([
      'PUT /api/v1/me/profile', 'POST /api/v1/body-weight', 'PUT /api/v1/nutrition/target'])
    expect(sent[0].body).toEqual({ birthDate: `${Number(TODAY.slice(0, 4)) - 30}${TODAY.slice(4)}`, sex: 'MALE',
      heightCm: 171, activityLevel: 'ACTIVE', goal: 'BULK' })
    expect(sent[1].body).toEqual({ date: TODAY, kg: 70.5 })
    expect(sent[2].body).toEqual({ formula: 'KATCH_MCARDLE', bodyFatPercent: 20 })
  })

  it('edits a saved profile without logging the unchanged weight again', async () => {
    const { requests, router } = renderApp('/onboarding', clientDay({
      [URL.target]: () => ({ status: 200, body: { formula: 'HARRIS_BENEDICT', bodyFatPercent: null, kcal: 1800 } }),
      'PUT /api/v1/me/profile': () => ({ status: 200, body: PROFILE }),
      'PUT /api/v1/nutrition/target': () => ({ status: 200, body: {} }),
    }))
    const user = userEvent.setup()

    expect(await screen.findByRole('status', { name: 'Age' })).toHaveTextContent('30')
    expect(screen.getByRole('button', { name: 'Female' })).toHaveAttribute('aria-pressed', 'true')
    expect(screen.getByRole('status', { name: 'Weight' })).toHaveTextContent('80.0')        // the latest weigh-in
    expect(screen.getByRole('button', { name: /Harris/ })).toHaveAttribute('aria-pressed', 'true')
    await user.click(screen.getByRole('button', { name: 'Next · choose goal' }))
    expect(screen.getByRole('button', { name: /Lose weight/ })).toHaveAttribute('aria-pressed', 'true')
    await user.click(screen.getByRole('button', { name: 'Save changes' }))

    await waitFor(() => expect(router.state.location.pathname).toBe('/me'))
    const sent = requests.filter((request) => request.method !== 'GET')
    expect(sent.map((request) => request.url)).toEqual(['/api/v1/me/profile', '/api/v1/nutrition/target'])
    expect(sent[0].body).toMatchObject({ birthDate: PROFILE.birthDate })                   // same age: same date
  })
})

describe('the profile', () => {
  const report = (from: string, to: string, workouts: number) => () => ({ status: 200, body: {
    title: 'Report', from, to, summary: { workouts, weightChangeKg: -0.4 },
    rows: [{ averageKcal: 1600 }, { averageKcal: 1700 }, { averageKcal: null }] } })
  const reports = {
    [`GET /api/v1/reports/weekly?date=${TODAY}`]: report(TODAY, addDays(TODAY, 6), 2),
    [`GET /api/v1/reports/weekly?date=${addDays(TODAY, -7)}`]: report(addDays(TODAY, -7), addDays(TODAY, -1), 4),
    [`GET /api/v1/reports/monthly?date=${TODAY}`]: report('2026-12-01', '2026-12-31', 9),
  }

  it('shows who the client is, their reports with CSV, and what comes later', async () => {
    renderApp('/me', clientDay({
      ...reports,
      [URL.coaches]: () => ({ status: 200, body: [{ id: 'l1', coachId: 'c1', coachEmail: 'maria@example.com',
        status: 'ACTIVE' }] }),
    }))

    expect(await screen.findByRole('heading', { name: 'ana' })).toBeInTheDocument()
    expect(await screen.findByText('Client · coached by maria')).toBeInTheDocument()
    const about = await screen.findByRole('region', { name: 'About you' })
    expect(about).toHaveTextContent('30years168cmModerateactivityCutgoal')
    expect(await screen.findByText('4 workouts · 1,650 kcal avg · −0.4 kg')).toBeInTheDocument()
    expect(screen.getByText('Monthly · December')).toBeInTheDocument()
    expect(screen.getAllByRole('button', { name: /as PDF, coming later/ })[0]).toBeDisabled()
    expect(screen.getByRole('button', { name: 'Delete account' })).toBeDisabled()
    expect(screen.getByRole('link', { name: /Privacy/ })).toHaveAttribute('href', '/me/privacy')
    expect(screen.getByRole('link', { name: 'Me' })).toHaveAttribute('aria-current', 'page')
  })

  it('downloads a report as CSV', async () => {
    const createObjectURL = vi.fn(() => 'blob:report')
    vi.stubGlobal('URL', Object.assign(globalThis.URL, { createObjectURL, revokeObjectURL: vi.fn() }))
    const click = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})
    const { requests } = renderApp('/me', clientDay({
      ...reports,
      [`GET /api/v1/reports/export?format=csv&period=monthly&date=${TODAY}`]: () => ({ status: 200, body: 'a,b' }),
    }))

    await userEvent.click(await screen.findByRole('button', { name: 'Download Monthly · December as CSV' }))

    await waitFor(() => expect(click).toHaveBeenCalled())
    expect(createObjectURL).toHaveBeenCalled()
    expect(requests.some((request) => request.url.includes('/reports/export?format=csv&period=monthly'))).toBe(true)
  })

  it('asks a client without a profile to finish it, and signs out', async () => {
    const { router } = renderApp('/me', clientDay({ ...reports, [URL.profile]: NO_PROFILE }))

    expect(await screen.findByRole('link', { name: /Finish your profile/ })).toHaveAttribute('href', '/onboarding')
    await userEvent.click(screen.getByRole('button', { name: 'Sign out' }))

    await waitFor(() => expect(router.state.location.pathname).toBe('/login'))
  })
})

describe('privacy', () => {
  it('changes who sees a kind of data, and the friend preview follows', async () => {
    const { requests } = renderApp('/me/privacy', clientDay({
      'PUT /api/v1/me/privacy': () => ({ status: 200, body: { visibility: { WEIGHT: 'FRIENDS', PHOTOS: 'PRIVATE',
        WORKOUTS: 'FRIENDS', NUTRITION: 'PRIVATE' } } }),
    }))

    const weight = await screen.findByRole('region', { name: 'Body weight' })
    expect(weight).toHaveTextContent('Visible to: Coach')
    const preview = screen.getByRole('region', { name: 'What a friend sees' })
    expect(preview).toHaveTextContent('— Body weight hidden')
    expect(preview).toHaveTextContent('✓ Workouts visible')

    await userEvent.click(within(weight).getByRole('button', { name: 'Friends' }))

    expect(await within(weight).findByText('Visible to: Friends')).toBeInTheDocument()
    expect(preview).toHaveTextContent('✓ Body weight visible')
    expect(requests.find((request) => request.method === 'PUT')?.body).toEqual({ visibility: { WEIGHT: 'FRIENDS' } })
  })
})

describe('notifications', () => {
  const now = new Date()
  const longAgo = new Date(now.getTime() - 10 * 86_400_000)
  const LIST = [
    { id: 'n1', type: 'PERSONAL_RECORD', title: 'New personal record: Barbell Bench Press',
      body: 'You lifted 42.5 kg.', createdAt: now.toISOString(), read: false },
    { id: 'n2', type: 'CHALLENGE_INVITATION', title: 'Challenge invitation from dan@example.com',
      body: '8 workouts in 14 days.', createdAt: now.toISOString(), read: false },
    { id: 'n3', type: 'NEW_PLAN', title: 'New plan from your coach', body: 'Starting Monday.',
      createdAt: longAgo.toISOString(), read: true },
  ]

  it('groups them into today and earlier, and filters them by kind', async () => {
    renderApp('/notifications', clientDay({ [URL.notifications]: () => ({ status: 200, body: LIST }) }))

    const todays = await screen.findByRole('region', { name: 'Today' })
    expect(within(todays).getAllByRole('listitem')).toHaveLength(2)
    expect(within(screen.getByRole('region', { name: 'Earlier' })).getByText('New plan from your coach')).toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: 'Social' }))
    expect(screen.getAllByRole('listitem')).toHaveLength(1)
    expect(screen.getByText('Challenge invitation from dan@example.com')).toBeInTheDocument()
  })

  it('marks one read when opened, and all with one tap', async () => {
    const { requests, router } = renderApp('/notifications', clientDay({
      [URL.notifications]: () => ({ status: 200, body: LIST }),
      'PUT /api/v1/notifications/n1/read': () => ({ status: 200, body: {} }),
      'PUT /api/v1/notifications/n2/read': () => ({ status: 200, body: {} }),
    }))

    await userEvent.click(await screen.findByRole('button', { name: 'Mark all read' }))
    await waitFor(() => expect(requests.filter((request) => request.method === 'PUT')).toHaveLength(2))

    await userEvent.click(screen.getByRole('button', { name: /Challenge invitation/ }))
    expect(router.state.location.pathname).toBe('/social')
    expect(requests.filter((request) => request.url === '/api/v1/notifications/n2/read')).toHaveLength(2)
  })
})
