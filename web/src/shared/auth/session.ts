/**
 * The signed-in user, read from the access token the backend issues (a JWT). The token's middle part is plain
 * base64 JSON: the app reads the email, role and expiry from it to show the right screens. It does not check the
 * signature: only the backend can, and it does on every request.
 */

export type Role = 'CLIENT' | 'COACH' | 'ADMIN'

export interface Session {
  token: string
  userId: string
  email: string
  role: Role
  /** When the token stops working, in milliseconds since 1970 (like `Date.now()`). */
  expiresAt: number
}

const STORAGE_KEY = 'fitsync.accessToken'
const REFRESH_KEY = 'fitsync.refreshToken'
const ROLES: readonly Role[] = ['CLIENT', 'COACH', 'ADMIN']

interface Claims {
  sub?: unknown
  email?: unknown
  roles?: unknown
  exp?: unknown
}

/** The session the token describes, or `null` for a token that is malformed or already expired. */
export function sessionFromToken(token: string, now: number = Date.now()): Session | null {
  const claims = decodeClaims(token)
  if (!claims) {
    return null
  }
  const role = Array.isArray(claims.roles) ? claims.roles.find((r): r is Role => ROLES.includes(r)) : undefined
  if (typeof claims.sub !== 'string' || typeof claims.email !== 'string' || !role || typeof claims.exp !== 'number') {
    return null
  }
  const expiresAt = claims.exp * 1000
  if (expiresAt <= now) {
    return null
  }
  return { token, userId: claims.sub, email: claims.email, role, expiresAt }
}

function decodeClaims(token: string): Claims | null {
  const payload = token.split('.')[1]
  if (!payload) {
    return null
  }
  try {
    const base64 = payload.replace(/-/g, '+').replace(/_/g, '/')
    const json = new TextDecoder().decode(Uint8Array.from(atob(base64), (c) => c.charCodeAt(0)))
    const claims: unknown = JSON.parse(json)
    return typeof claims === 'object' && claims !== null ? (claims as Claims) : null
  } catch {
    return null
  }
}

/** The session kept from an earlier visit ("keep me signed in"), if its token still works. */
export function loadSession(storage: Storage = localStorage, now: number = Date.now()): Session | null {
  const token = storage.getItem(STORAGE_KEY)
  const session = token ? sessionFromToken(token, now) : null
  if (token && !session) {
    storage.removeItem(STORAGE_KEY)
  }
  return session
}

export function saveSession(session: Session, storage: Storage = localStorage): void {
  storage.setItem(STORAGE_KEY, session.token)
}

export function clearSession(storage: Storage = localStorage): void {
  storage.removeItem(STORAGE_KEY)
  storage.removeItem(REFRESH_KEY)
}

/**
 * The refresh token (FR-01): a random secret the backend exchanges for a new access token when the 15-minute one
 * runs out, so the user stays signed in for up to 7 days of not using the app. Each one works once.
 */
export function loadRefreshToken(storage: Storage = localStorage): string | null {
  return storage.getItem(REFRESH_KEY)
}

export function saveRefreshToken(refreshToken: string, storage: Storage = localStorage): void {
  storage.setItem(REFRESH_KEY, refreshToken)
}
