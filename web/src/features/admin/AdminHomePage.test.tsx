import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { createMemoryRouter, RouterProvider } from 'react-router'
import { describe, expect, it } from 'vitest'
import { routes } from '../../app/App'
import { Providers } from '../../app/Providers'
import { fakeBackend, type Handler } from '../../test/fakeBackend'
import { fakeToken } from '../../test/tokens'

const EXERCISES = [
  { id: 'ex-bench', name: 'Barbell Bench Press', muscleGroup: 'CHEST', equipment: 'BARBELL', type: 'COMPOUND', weightStepKg: 2.5 },
  { id: 'ex-squat', name: 'Back Squat', muscleGroup: 'QUADRICEPS', equipment: 'BARBELL', type: 'COMPOUND', weightStepKg: 2.5 },
  { id: 'ex-press', name: 'Leg Press', muscleGroup: 'QUADRICEPS', equipment: 'MACHINE', type: 'COMPOUND', weightStepKg: 5 },
]

function renderAdmin(path: string, handlers: Record<string, Handler> = {}) {
  localStorage.setItem('fitsync.accessToken', fakeToken({
    sub: 'a5', email: 'admin@fitsync.test', roles: ['ADMIN'], exp: Math.floor(Date.now() / 1000) + 3600,
  }))
  const requests = fakeBackend({ 'GET /api/v1/exercises': () => ({ status: 200, body: EXERCISES }), ...handlers })
  render(<Providers><RouterProvider router={createMemoryRouter(routes, { initialEntries: [path] })} /></Providers>)
  return requests
}

describe('the administrator', () => {
  it('lands on the catalogue, filters it, and never asks for client or coach data', async () => {
    const requests = renderAdmin('/')
    const user = userEvent.setup()

    expect(await screen.findByRole('heading', { name: 'Catalog' })).toBeInTheDocument()
    expect(screen.getByText('Admin')).toBeInTheDocument()
    expect(await screen.findByRole('button', { name: 'Exercises · 3' })).toBeInTheDocument()
    const nav = screen.getByRole('navigation', { name: 'Main' })
    expect(within(nav).getByRole('link', { name: /Users & roles/ })).toHaveAttribute('href', '/admin/users')
    expect(within(nav).getByText('Moderation').closest('[aria-disabled]')).toHaveTextContent('later')
    expect(screen.getByRole('region', { name: 'About this role' })).toHaveTextContent('every client and coach screen refuses this role')

    const table = screen.getByRole('region', { name: 'Exercises' })
    expect(within(table).getAllByRole('row')).toHaveLength(4)                          // a header and 3 exercises
    await user.click(within(table).getByRole('button', { name: 'Legs' }))
    expect(within(table).queryByText('Barbell Bench Press')).not.toBeInTheDocument()
    await user.type(within(table).getByLabelText('Search exercises'), 'press')
    expect(within(table).getAllByRole('row')).toHaveLength(2)
    expect(within(table).getByText('5 kg')).toBeInTheDocument()

    expect(requests.map((request) => request.url)).toEqual(['/api/v1/exercises'])     // no client or coach data asked
  })

  it('corrects an exercise’s weight step and adds a food (FR-29)', async () => {
    const requests = renderAdmin('/', {
      'PUT /api/v1/admin/exercises/ex-press': (body) => ({ status: 200, body: { id: 'ex-press', ...(body as object) } }),
      'POST /api/v1/admin/foods': (body) => ({ status: 201, body: { id: 'f9', ...(body as object) } }),
    })
    const user = userEvent.setup()

    await user.click(await screen.findByRole('button', { name: 'Edit Leg Press' }))
    const form = screen.getByRole('form', { name: 'Edit exercise' })
    const step = within(form).getByLabelText('Minimum weight step (kg)')
    await user.clear(step)
    await user.type(step, '2.5')
    await user.click(within(form).getByRole('button', { name: 'Save' }))
    await waitFor(() => expect(screen.queryByRole('form', { name: 'Edit exercise' })).not.toBeInTheDocument())
    expect(requests.find((request) => request.method === 'PUT')?.body).toEqual({ name: 'Leg Press',
      muscleGroup: 'QUADRICEPS', equipment: 'MACHINE', type: 'COMPOUND', weightStepKg: 2.5 })

    await user.click(screen.getByRole('button', { name: 'Foods' }))
    await user.click(screen.getByRole('button', { name: '+ Food' }))
    const food = screen.getByRole('form', { name: 'New food' })
    await user.type(within(food).getByLabelText('Name'), 'Skyr')
    await user.clear(within(food).getByLabelText('kcal per 100 g'))
    await user.type(within(food).getByLabelText('kcal per 100 g'), '63')
    await user.click(within(food).getByRole('button', { name: 'Save' }))
    await waitFor(() => expect(requests.some((request) => request.method === 'POST')).toBe(true))
    expect(requests.find((request) => request.method === 'POST')?.body).toEqual({ name: 'Skyr', kcal: 63, proteinG: 0,
      carbsG: 0, fatG: 0 })
  })

  it('changes a role and suspends an account, but not their own (FR-29)', async () => {
    let users = [
      { id: 'a5', email: 'admin@fitsync.test', role: 'ADMIN', status: 'ACTIVE', registeredAt: '2026-12-01T10:00:00Z' },
      { id: 'u1', email: 'dan@example.com', role: 'CLIENT', status: 'ACTIVE', registeredAt: '2026-12-02T10:00:00Z' },
    ]
    const requests = renderAdmin('/admin/users', {
      'GET /api/v1/admin/users': () => ({ status: 200, body: users }),
      'PATCH /api/v1/admin/users/u1': (body) => {
        users = users.map((user) => (user.id === 'u1' ? { ...user, ...(body as object) } : user))
        return { status: 200, body: users[1] }
      },
    })
    const user = userEvent.setup()

    const totals = await screen.findByRole('region', { name: 'Totals' })
    await waitFor(() => expect(totals).toHaveTextContent('Total users2'))
    expect(screen.getByLabelText('Role of admin@fitsync.test')).toBeDisabled()
    await user.selectOptions(screen.getByLabelText('Role of dan@example.com'), 'COACH')
    await waitFor(() => expect(screen.getByLabelText('Role of dan@example.com')).toHaveValue('COACH'))
    await user.click(screen.getByRole('button', { name: 'Suspend' }))
    expect(await screen.findByRole('button', { name: 'Reactivate' })).toBeInTheDocument()
    expect(totals).toHaveTextContent('Suspended1')
    expect(requests.filter((request) => request.method === 'PATCH').map((request) => request.body))
      .toEqual([{ role: 'COACH' }, { status: 'SUSPENDED' }])
  })
})
