import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { useState, type ReactNode } from 'react'
import { ApiError } from '../shared/api/client'
import { AuthProvider } from '../shared/auth/AuthContext'

/**
 * A failed read is tried once more only when asking again can help: a dropped connection or a server error (5xx).
 * A 4xx answer (not found, forbidden…) would come back the same.
 */
export function retryOnce(failures: number, error: Error): boolean {
  return failures < 1 && !(error instanceof ApiError && error.status < 500)
}

/** Server state (TanStack Query) and the signed-in user, around the whole app. */
export function Providers({ children }: { children: ReactNode }) {
  const [queryClient] = useState(
    () => new QueryClient({ defaultOptions: { queries: { retry: retryOnce, refetchOnWindowFocus: false } } }),
  )
  return (
    <QueryClientProvider client={queryClient}>
      <AuthProvider>{children}</AuthProvider>
    </QueryClientProvider>
  )
}
