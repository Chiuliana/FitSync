import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { createMemoryRouter, RouterProvider } from 'react-router'
import { describe, expect, it, vi } from 'vitest'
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

function answer(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } })
}

describe('signing in', () => {
  it('sends a visitor to sign in, then back to the page they wanted', async () => {
    const token = clientToken()
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockResolvedValue(answer(200, { accessToken: token }))
    const router = renderAt('/')

    expect(await screen.findByRole('heading', { name: 'Sign in' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Sign in' })).toBeDisabled()
    await userEvent.type(screen.getByLabelText('Email'), 'ana@example.com')
    await userEvent.type(screen.getByLabelText('Password'), 'gym-2026')
    await userEvent.click(screen.getByRole('button', { name: 'Sign in' }))

    expect(await screen.findByRole('heading', { name: 'Hi, ana@example.com' })).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/')
    expect(fetchMock.mock.calls[0][0]).toBe('/api/v1/auth/login')
    expect(JSON.parse(fetchMock.mock.calls[0][1]?.body as string)).toEqual({
      email: 'ana@example.com',
      password: 'gym-2026',
    })
    expect(localStorage.getItem('fitsync.accessToken')).toBe(token)
  })

  it('shows the backend message when the credentials are wrong', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      answer(401, { detail: 'Wrong email or password', code: 'identity.credentials.invalid' }),
    )
    renderAt('/login')

    await userEvent.type(screen.getByLabelText('Email'), 'ana@example.com')
    await userEvent.type(screen.getByLabelText('Password'), 'wrong')
    await userEvent.click(screen.getByRole('button', { name: 'Sign in' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Wrong email or password')
    expect(localStorage.getItem('fitsync.accessToken')).toBeNull()
  })

  it('refuses a token it cannot read', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(answer(200, { accessToken: 'not-a-jwt' }))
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
    renderAt('/login')                                           // already signed in: no sign-in form

    expect(await screen.findByRole('button', { name: 'Start workout' })).toBeInTheDocument()
    await userEvent.click(screen.getByRole('button', { name: 'Sign out' }))

    expect(await screen.findByRole('heading', { name: 'Sign in' })).toBeInTheDocument()
    expect(localStorage.getItem('fitsync.accessToken')).toBeNull()
  })

  it('sees the coach home as a coach, and unknown pages lead home', async () => {
    localStorage.setItem('fitsync.accessToken', fakeToken({
      sub: 'c1', email: 'maria@example.com', roles: ['COACH'], exp: Math.floor(Date.now() / 1000) + 3600,
    }))
    const router = renderAt('/nowhere')

    expect(await screen.findByText('Your clients will appear here.')).toBeInTheDocument()
    expect(router.state.location.pathname).toBe('/')
  })
})
