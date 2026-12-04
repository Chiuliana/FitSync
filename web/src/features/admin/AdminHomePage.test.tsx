import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { createMemoryRouter, RouterProvider } from 'react-router'
import { describe, expect, it } from 'vitest'
import { routes } from '../../app/App'
import { Providers } from '../../app/Providers'
import { fakeBackend } from '../../test/fakeBackend'
import { fakeToken } from '../../test/tokens'

const EXERCISES = [
  { id: 'ex-bench', name: 'Barbell Bench Press', muscleGroup: 'CHEST', equipment: 'BARBELL', type: 'COMPOUND', weightStepKg: 2.5 },
  { id: 'ex-squat', name: 'Back Squat', muscleGroup: 'QUADRICEPS', equipment: 'BARBELL', type: 'COMPOUND', weightStepKg: 2.5 },
  { id: 'ex-press', name: 'Leg Press', muscleGroup: 'QUADRICEPS', equipment: 'MACHINE', type: 'COMPOUND', weightStepKg: 5 },
]

function renderAdmin() {
  localStorage.setItem('fitsync.accessToken', fakeToken({
    sub: 'a5', email: 'admin@fitsync.test', roles: ['ADMIN'], exp: Math.floor(Date.now() / 1000) + 3600,
  }))
  const requests = fakeBackend({ 'GET /api/v1/exercises': () => ({ status: 200, body: EXERCISES }) })
  render(<Providers><RouterProvider router={createMemoryRouter(routes, { initialEntries: ['/'] })} /></Providers>)
  return requests
}

describe('the administrator', () => {
  it('lands on their own page with the catalogue, and the screens of later versions marked', async () => {
    const requests = renderAdmin()
    const user = userEvent.setup()

    expect(await screen.findByRole('heading', { name: 'Catalog' })).toBeInTheDocument()
    expect(screen.getByText('Admin')).toBeInTheDocument()
    expect(await screen.findByText('Exercises · 3')).toBeInTheDocument()
    const nav = screen.getByRole('navigation', { name: 'Main' })
    expect(within(nav).getByText('Users & roles').closest('[aria-disabled]')).toHaveTextContent('later')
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
})
