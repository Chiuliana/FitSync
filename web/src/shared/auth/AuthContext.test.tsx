import { act, render, renderHook } from '@testing-library/react'
import type { ReactNode } from 'react'
import { describe, expect, it, vi } from 'vitest'
import { clientToken } from '../../test/tokens'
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
