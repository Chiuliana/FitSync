import { act, render, renderHook, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useState, type ReactNode } from 'react'
import { describe, expect, it, vi } from 'vitest'
import { fakeBackend } from '../../test/fakeBackend'
import { clientToken, fakeToken } from '../../test/tokens'
import { AuthProvider, useAuth } from './AuthContext'

const wrapper = ({ children }: { children: ReactNode }) => <AuthProvider>{children}</AuthProvider>

describe('the api of a signed-in user', () => {
  it('carries the token', async () => {
    const token = clientToken()
    localStorage.setItem('fitsync.accessToken', token)
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockResolvedValue(new Response('[]', { status: 200 }))
    const { result } = renderHook(() => useAuth(), { wrapper })

    await act(() => result.current.api('/api/v1/exercises'))

    expect(fetchMock.mock.calls[0][1]?.headers).toMatchObject({ Authorization: `Bearer ${token}` })
  })

  it('signs the user out when the backend no longer accepts the token', async () => {
    localStorage.setItem('fitsync.accessToken', clientToken())
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(new Response(null, { status: 401 }))
    const { result } = renderHook(() => useAuth(), { wrapper })

    await act(() => expect(result.current.api('/api/v1/me/plan')).rejects.toMatchObject({ status: 401 }))

    expect(result.current.session).toBeNull()
    expect(localStorage.getItem('fitsync.accessToken')).toBeNull()
  })

  it('keeps the user signed in on other errors', async () => {
    localStorage.setItem('fitsync.accessToken', clientToken())
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(new Response(null, { status: 404 }))
    const { result } = renderHook(() => useAuth(), { wrapper })

    await act(() => expect(result.current.api('/api/v1/me/plan')).rejects.toMatchObject({ status: 404 }))

    expect(result.current.session).not.toBeNull()
  })
})

it('useAuth outside the provider is a programming mistake', () => {
  vi.spyOn(console, 'error').mockImplementation(() => {})
  function Orphan() {
    useAuth()
    return null
  }
  expect(() => render(<Orphan />)).toThrow('useAuth must be used inside <AuthProvider>')
})

/** FR-01, NFR-01 (Phase 2): the app renews the 15-minute access token with the refresh token, without the user. */

const inSeconds = (seconds: number) => Math.floor(Date.now() / 1000) + seconds
const token = (exp: number) => fakeToken({ sub: 'a1', email: 'ana@example.com', roles: ['CLIENT'], exp })

function Probe() {
  const { session, restoring, api, signOut } = useAuth()
  const [answer, setAnswer] = useState('')
  const load = () => Promise.all([api('/api/v1/a'), api('/api/v1/b')])
    .then((results) => setAnswer(JSON.stringify(results)))
    .catch((error: Error) => setAnswer(error.message))
  return (
    <div>
      <p>{restoring ? 'restoring' : session ? `signed in as ${session.email}` : 'signed out'}</p>
      <button type="button" onClick={load}>Load</button>
      <button type="button" onClick={signOut}>Sign out</button>
      <output>{answer}</output>
    </div>
  )
}

function signedIn(accessExp: number) {
  localStorage.setItem('fitsync.accessToken', token(accessExp))
  localStorage.setItem('fitsync.refreshToken', 'refresh-1')
}

const renderProbe = () => render(<AuthProvider><Probe /></AuthProvider>)

describe('the session', () => {
  it('is renewed at start-up when the kept access token has run out', async () => {
    signedIn(inSeconds(-60))
    const fresh = token(inSeconds(900))
    const requests = fakeBackend({
      'POST /api/v1/auth/refresh': () => ({ status: 200, body: { accessToken: fresh, refreshToken: 'refresh-2' } }),
    })
    renderProbe()

    expect(await screen.findByText('signed in as ana@example.com')).toBeInTheDocument()
    expect(requests).toEqual([{ method: 'POST', url: '/api/v1/auth/refresh', body: { refreshToken: 'refresh-1' } }])
    expect(localStorage.getItem('fitsync.accessToken')).toBe(fresh)
    expect(localStorage.getItem('fitsync.refreshToken')).toBe('refresh-2')       // each token works only once
  })

  it('renews once after a 401 and sends the requests again', async () => {
    signedIn(inSeconds(3600))
    let renewed = false
    const requests = fakeBackend({
      'GET /api/v1/a': () => (renewed ? { status: 200, body: { a: 1 } } : { status: 401 }),
      'GET /api/v1/b': () => (renewed ? { status: 200, body: { b: 2 } } : { status: 401 }),
      'POST /api/v1/auth/refresh': () => {
        renewed = true
        return { status: 200, body: { accessToken: token(inSeconds(900)), refreshToken: 'refresh-2' } }
      },
    })
    renderProbe()

    await userEvent.click(screen.getByRole('button', { name: 'Load' }))

    expect(await screen.findByText('[{"a":1},{"b":2}]')).toBeInTheDocument()
    expect(requests.filter((request) => request.url === '/api/v1/auth/refresh')).toHaveLength(1)   // shared
    expect(screen.getByText('signed in as ana@example.com')).toBeInTheDocument()
  })

  it('renews before a request when the token is about to run out', async () => {
    signedIn(inSeconds(10))
    const requests = fakeBackend({
      'GET /api/v1/a': () => ({ status: 200, body: 'a' }),
      'GET /api/v1/b': () => ({ status: 200, body: 'b' }),
      'POST /api/v1/auth/refresh': () => ({ status: 200, body: { accessToken: token(inSeconds(900)), refreshToken: 'r2' } }),
    })
    renderProbe()

    await userEvent.click(screen.getByRole('button', { name: 'Load' }))

    expect(await screen.findByText('["a","b"]')).toBeInTheDocument()
    expect(requests.map((request) => request.url)).toEqual(['/api/v1/auth/refresh', '/api/v1/a', '/api/v1/b'])
  })

  it('ends when the renewal is refused', async () => {
    signedIn(inSeconds(3600))
    fakeBackend({
      'GET /api/v1/a': () => ({ status: 401 }),
      'GET /api/v1/b': () => ({ status: 401 }),
      'POST /api/v1/auth/refresh': () => ({
        status: 401, body: { detail: 'The session has ended; sign in again', code: 'identity.refresh-token.invalid' },
      }),
    })
    renderProbe()

    await userEvent.click(screen.getByRole('button', { name: 'Load' }))

    expect(await screen.findByText('signed out')).toBeInTheDocument()
    expect(localStorage.getItem('fitsync.accessToken')).toBeNull()
    expect(localStorage.getItem('fitsync.refreshToken')).toBeNull()
  })

  it('ends on the server too when the user signs out', async () => {
    signedIn(inSeconds(3600))
    const requests = fakeBackend({ 'POST /api/v1/auth/logout': () => ({ status: 204 }) })
    renderProbe()

    await userEvent.click(screen.getByRole('button', { name: 'Sign out' }))

    expect(screen.getByText('signed out')).toBeInTheDocument()
    await waitFor(() => expect(requests).toEqual([
      { method: 'POST', url: '/api/v1/auth/logout', body: { refreshToken: 'refresh-1' } },
    ]))
    expect(localStorage.getItem('fitsync.refreshToken')).toBeNull()
  })
})
