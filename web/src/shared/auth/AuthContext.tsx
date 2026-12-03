import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from 'react'
import { ApiError, apiFetch, type ApiOptions } from '../api/client'
import { clearSession, loadSession, saveSession, sessionFromToken, type Session } from './session'

interface AuthState {
  session: Session | null
  signIn: (email: string, password: string) => Promise<Session>
  signOut: () => void
  /** Like {@link apiFetch}, with the user's token; a 401 means the token no longer works, so the user is signed out. */
  api: <T>(path: string, options?: Omit<ApiOptions, 'token'>) => Promise<T>
}

interface TokenResponse {
  accessToken: string
}

const AuthContext = createContext<AuthState | null>(null)

export function AuthProvider({ children }: { children: ReactNode }) {
  const [session, setSession] = useState<Session | null>(() => loadSession())

  const signOut = useCallback(() => {
    clearSession()
    setSession(null)
  }, [])

  const signIn = useCallback(async (email: string, password: string) => {
    const { accessToken } = await apiFetch<TokenResponse>('/api/v1/auth/login', {
      method: 'POST',
      body: { email, password },
    })
    const signedIn = sessionFromToken(accessToken)
    if (!signedIn) {
      throw new ApiError(500, 'The server sent a token the app cannot read')
    }
    saveSession(signedIn)
    setSession(signedIn)
    return signedIn
  }, [])

  const api = useCallback(
    async <T,>(path: string, options: Omit<ApiOptions, 'token'> = {}) => {
      try {
        return await apiFetch<T>(path, { ...options, token: session?.token })
      } catch (error) {
        if (error instanceof ApiError && error.status === 401) {
          signOut()
        }
        throw error
      }
    },
    [session, signOut],
  )

  const value = useMemo(() => ({ session, signIn, signOut, api }), [session, signIn, signOut, api])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export function useAuth(): AuthState {
  const auth = useContext(AuthContext)
  if (!auth) {
    throw new Error('useAuth must be used inside <AuthProvider>')
  }
  return auth
}
