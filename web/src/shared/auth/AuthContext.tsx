import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState, type ReactNode } from 'react'
import { ApiError, apiDownload, apiFetch, type ApiOptions, type DownloadedFile } from '../api/client'
import {
  clearSession, loadRefreshToken, loadSession, saveRefreshToken, saveSession, sessionFromToken, type Session,
} from './session'

interface AuthState {
  session: Session | null
  /** True while a kept session is being renewed at start-up (its access token had run out). */
  restoring: boolean
  signIn: (email: string, password: string) => Promise<Session>
  signOut: () => void
  /**
   * Like {@link apiFetch}, with the user's token. When the token has run out (or the backend answers 401), the
   * session is renewed with the refresh token and the request is sent again; the user is signed out only when the
   * renewal is refused.
   */
  api: <T>(path: string, options?: Omit<ApiOptions, 'token'>) => Promise<T>
  /** Like {@link apiDownload}, with the same renewal. */
  download: (path: string) => Promise<DownloadedFile>
}

interface TokenResponse {
  accessToken: string
  refreshToken?: string
}

/** Renew a little early, so a request never leaves with a token that runs out on the way. */
const EARLY_MS = 30_000

const AuthContext = createContext<AuthState | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<Session | null>(() => loadSession())
  const [restoring, setRestoring] = useState(() => session === null && loadRefreshToken() !== null)
  const current = useRef(session)
  /** The renewal in progress: requests that need one at the same moment share it (a token works only once). */
  const renewing = useRef<Promise<Session | null> | null>(null)

  const keep = useCallback((tokens: TokenResponse): Session => {
    const next = sessionFromToken(tokens.accessToken)
    if (!next) {
      throw new ApiError(500, 'The server sent a token the app cannot read')
    }
    saveSession(next)
    if (tokens.refreshToken) {
      saveRefreshToken(tokens.refreshToken)
    }
    current.current = next
    setSession(next)
    return next
  }, [])

  const forget = useCallback(() => {
    clearSession()
    current.current = null
    setSession(null)
  }, [])

  const signOut = useCallback(() => {
    const refreshToken = loadRefreshToken()
    forget()
    if (refreshToken) {                                    // ends the session on the server too; nothing to wait for
      apiFetch('/api/v1/auth/logout', { method: 'POST', body: { refreshToken } }).catch(() => undefined)
    }
  }, [forget])

  /** A new session from the refresh token, or `null` (signed out) when there is none or it is refused. */
  const renew = useCallback((): Promise<Session | null> => {
    if (!renewing.current) {
      const refreshToken = loadRefreshToken()
      renewing.current = (refreshToken
        ? apiFetch<TokenResponse>('/api/v1/auth/refresh', { method: 'POST', body: { refreshToken } }).then(keep)
        : Promise.reject(new ApiError(401, 'Not signed in')))
        .catch((error: unknown) => {
          if (error instanceof ApiError && error.status === 401) {
            forget()
            return null
          }
          throw error                                      // offline or a server error: keep the session for later
        })
        .finally(() => {
          renewing.current = null
        })
    }
    return renewing.current
  }, [forget, keep])

  useEffect(() => {
    if (restoring) {
      renew().catch(() => undefined).finally(() => setRestoring(false))
    }
  }, [restoring, renew])

  const signIn = useCallback(async (email: string, password: string) => {
    const tokens = await apiFetch<TokenResponse>('/api/v1/auth/login', { method: 'POST', body: { email, password } })
    return keep(tokens)
  }, [keep])

  /** Runs a request with a working token, renewing first when it is about to run out and once more after a 401. */
  const withToken = useCallback(async <T,>(send: (token: string | undefined) => Promise<T>): Promise<T> => {
    let active = current.current
    if (active && active.expiresAt - Date.now() < EARLY_MS && loadRefreshToken()) {
      active = await renew()
    }
    try {
      return await send(active?.token)
    } catch (error) {
      if (!(error instanceof ApiError && error.status === 401)) {
        throw error
      }
      const renewed = loadRefreshToken() ? await renew() : null
      if (!renewed) {
        forget()
        throw error
      }
      return send(renewed.token)
    }
  }, [forget, renew])

  const api = useCallback(
    <T,>(path: string, options: Omit<ApiOptions, 'token'> = {}) =>
      withToken((token) => apiFetch<T>(path, { ...options, token })),
    [withToken],
  )

  const download = useCallback((path: string) => withToken((token) => apiDownload(path, token)), [withToken])

  const value = useMemo(
    () => ({ session, restoring, signIn, signOut, api, download }),
    [session, restoring, signIn, signOut, api, download],
  )
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth(): AuthState {
  const auth = useContext(AuthContext)
  if (!auth) {
    throw new Error('useAuth must be used inside <AuthProvider>')
  }
  return auth
}
