import { CoachHomePage } from '../features/coach/CoachHomePage'
import { TodayPage } from '../features/today/TodayPage'
import { useAuth } from '../shared/auth/AuthContext'

/** "/" is each role's first screen: Today for a client (FR-26), the coach's page for a coach. */
export function HomeRoute() {
  const { session } = useAuth()
  return session?.role === 'COACH' ? <CoachHomePage /> : <TodayPage />
}
