import type { ReactNode } from 'react'
import { Navigate, useLocation } from 'react-router'
import { useAuth } from '../shared/auth/AuthContext'

/** Shows the page only to a signed-in user; anybody else goes to sign in and comes back afterwards. */
export function RequireAuth({ children }: { children: ReactNode }) {
  const { session, restoring } = useAuth()
  const location = useLocation()
  if (restoring) {
    return null                                        // a moment: the kept session is being renewed
  }
  if (!session) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />
  }
  return children
}
