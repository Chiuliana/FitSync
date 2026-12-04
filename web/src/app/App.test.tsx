import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { createMemoryRouter, RouterProvider } from 'react-router'
import { describe, expect, it } from 'vitest'
import { fakeBackend } from '../test/fakeBackend'
import { clientToken, fakeToken } from '../test/tokens'
import { routes } from './App'
import { Providers } from './Providers'

function renderAt(path: string) {
  const router = createMemoryRouter(routes, { initialEntries: [path] })
  render(
    <Providers>
      <RouterProvider router={router} />
    </Providers>,
  )
  return router
}

/** The sign-in endpoint answering `status` with `body`; every other request is 404 (the screens show an error). */
function login(status: number, body: unknown) {
  return fakeBackend({ 'POST /api/v1/auth/login': () => ({ status, body }) })
}

describe('signing in', () => {
  it('sends a visitor to sign in, then back to the page they wanted', async () => {
    const token = clientToken()
    const requests = login(200, { accessToken: token })
    const router = renderAt('/')

    expect(await screen.findByRole('heading', { name: 'Welcome back' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Sign in' })).toBeDisabled()
    await userEvent.type(screen.getByLabelText('Email'), 'ana@example.com')
    await userEvent.type(screen.getByLabelText('Password'), 'gym-2026')
    await userEvent.click(screen.getByRole('button', { name: 'Sign in' }))

    expect(await screen.findByRole('heading', { name: 'ana' })).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/')
    expect(requests[0].url).toBe('/api/v1/auth/login')
    expect(requests[0].body).toEqual({
      email: 'ana@example.com',
      password: 'gym-2026',
    })
    expect(localStorage.getItem('fitsync.accessToken')).toBe(token)
  })

  it('shows the backend message when the credentials are wrong', async () => {
    login(401, { detail: 'Wrong email or password', code: 'identity.credentials.invalid' })
    renderAt('/login')

    await userEvent.type(screen.getByLabelText('Email'), 'ana@example.com')
    await userEvent.type(screen.getByLabelText('Password'), 'wrong')
    await userEvent.click(screen.getByRole('button', { name: 'Sign in' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Wrong email or password')
    expect(localStorage.getItem('fitsync.accessToken')).toBeNull()
  })

  it('refuses a token it cannot read', async () => {
    login(200, { accessToken: 'not-a-jwt' })
    renderAt('/login')

    await userEvent.type(screen.getByLabelText('Email'), 'ana@example.com')
    await userEvent.type(screen.getByLabelText('Password'), 'gym-2026')
    await userEvent.click(screen.getByRole('button', { name: 'Sign in' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('The server sent a token the app cannot read')
  })
})

describe('a signed-in user', () => {
  it('stays signed in on the next visit and can sign out', async () => {
    localStorage.setItem('fitsync.accessToken', clientToken())
    fakeBackend({})
    renderAt('/login')                                           // already signed in: no sign-in form

    expect(await screen.findByRole('button', { name: 'Start workout' })).toBeInTheDocument()
    await userEvent.click(screen.getByRole('link', { name: 'Profile' }))         // signing out is on the profile
    await userEvent.click(await screen.findByRole('button', { name: 'Sign out' }))

    expect(await screen.findByRole('heading', { name: 'Welcome back' })).toBeInTheDocument()
    expect(localStorage.getItem('fitsync.accessToken')).toBeNull()
  })

  it('sees the coach home as a coach, and unknown pages lead home', async () => {
    localStorage.setItem('fitsync.accessToken', fakeToken({
      sub: 'c1', email: 'maria@example.com', roles: ['COACH'], exp: Math.floor(Date.now() / 1000) + 3600,
    }))
    fakeBackend({
      'GET /api/v1/coach/clients': () => ({ status: 200, body: [] }),
      'GET /api/v1/coach/suggestions': () => ({ status: 200, body: [] }),
    })
    const router = renderAt('/nowhere')

    expect(await screen.findByText('No clients yet. Invite one by email.')).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/')
  })
})
