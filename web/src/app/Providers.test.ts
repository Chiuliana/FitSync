import { describe, expect, it } from 'vitest'
import { ApiError } from '../shared/api/client'
import { retryOnce } from './Providers'

describe('retryOnce', () => {
  it('tries again once after a dropped connection or a server error', () => {
    expect(retryOnce(0, new TypeError('Failed to fetch'))).toBe(true)
    expect(retryOnce(0, new ApiError(503, 'Unavailable'))).toBe(true)
    expect(retryOnce(1, new ApiError(503, 'Unavailable'))).toBe(false)
  })

  it('does not ask again when the answer would be the same', () => {
    expect(retryOnce(0, new ApiError(404, 'Not Found'))).toBe(false)
    expect(retryOnce(0, new ApiError(403, 'Forbidden'))).toBe(false)
  })
})
