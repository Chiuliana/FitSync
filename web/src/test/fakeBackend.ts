import { vi } from 'vitest'

/**
 * A pretend backend for screen tests: answers `fetch` like the Spring API would, from handlers keyed by
 * "METHOD /path". Every request is recorded, so a test can check what the screen sent.
 */
export type Handler = (body: unknown, url: string) => { status: number; body?: unknown }

export function fakeBackend(handlers: Record<string, Handler>) {
  const requests: { method: string; url: string; body: unknown }[] = []
  vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
    const url = String(input)
    const method = init?.method ?? 'GET'
    const body = init?.body ? JSON.parse(String(init.body)) : undefined
    requests.push({ method, url, body })
    const handler = handlers[`${method} ${url}`]
    const answer = handler ? handler(body, url) : { status: 404, body: { title: 'Not Found' } }
    return new Response(answer.body === undefined ? null : JSON.stringify(answer.body), {
      status: answer.status,
      headers: { 'Content-Type': 'application/json' },
    })
  })
  return requests
}
