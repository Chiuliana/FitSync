import { AdminHomePage } from '../features/admin/AdminHomePage'
import { CoachHomePage } from '../features/coach/CoachHomePage'
import { TodayPage } from '../features/today/TodayPage'
import { useAuth } from '../shared/auth/AuthContext'

/** "/" is each role's first screen: Today for a client (FR-26), the coach's page for a coach, the admin's for an admin. */
export function HomeRoute() {
  const { session } = useAuth()
  switch (session?.role) {
    case 'COACH':
      return <CoachHomePage />
    case 'ADMIN':
      return <AdminHomePage />
    default:
      return <TodayPage />
  }
}
