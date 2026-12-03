import { describe, expect, it, vi } from 'vitest'
import { ApiError, apiFetch } from './client'

function answer(status: number, body?: unknown): Response {
  return new Response(body === undefined ? null : JSON.stringify(body), {
    status,
    headers: body === undefined ? {} : { 'Content-Type': 'application/json' },
  })
}

describe('apiFetch', () => {
  it('sends JSON with the token and reads the JSON answer', async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockResolvedValue(answer(201, { id: 'w1' }))

    const result = await apiFetch<{ id: string }>('/api/v1/workouts', { method: 'POST', body: {}, token: 'abc' })

    expect(result).toEqual({ id: 'w1' })
    const [url, init] = fetchMock.mock.calls[0]
    expect(url).toBe('/api/v1/workouts')
    expect(init?.method).toBe('POST')
    expect(init?.body).toBe('{}')
    expect(init?.headers).toMatchObject({ Authorization: 'Bearer abc', 'Content-Type': 'application/json' })
  })

  it('sends a GET without a body or a token when none is given', async () => {
    const fetchMock = vi.spyOn(globalThis, 'fetch').mockResolvedValue(answer(200, []))

    await apiFetch('/api/v1/exercises')

    const init = fetchMock.mock.calls[0][1]
    expect(init?.method).toBe('GET')
    expect(init?.body).toBeUndefined()
    expect(init?.headers).not.toHaveProperty('Authorization')
    expect(init?.headers).not.toHaveProperty('Content-Type')
  })

  it('turns a Problem Details answer into an ApiError with the stable code', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      answer(409, { title: 'Conflict', detail: 'Already reviewed', code: 'training.suggestion.already-reviewed' }),
    )

    const error = await apiFetch('/api/v1/x').catch((e: unknown) => e)

    expect(error).toBeInstanceOf(ApiError)
    expect(error).toMatchObject({ status: 409, code: 'training.suggestion.already-reviewed', message: 'Already reviewed' })
  })

  it('falls back to the title, then to the status, when the error has less to say', async () => {
    vi.spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(answer(404, { title: 'Not Found' }))
      .mockResolvedValueOnce(answer(403))

    await expect(apiFetch('/a')).rejects.toMatchObject({ message: 'Not Found', code: undefined })
    await expect(apiFetch('/b')).rejects.toMatchObject({ status: 403, message: 'Request failed (403)' })
  })

  it('returns nothing for 204 No Content', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(answer(204))

    await expect(apiFetch('/api/v1/x', { method: 'DELETE' })).resolves.toBeUndefined()
  })
})
