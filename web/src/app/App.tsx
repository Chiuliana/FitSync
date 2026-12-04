import { createBrowserRouter, Navigate, RouterProvider, type RouteObject } from 'react-router'
import { LoginPage } from '../features/auth/LoginPage'
import { BodyMetricsPage } from '../features/body/BodyMetricsPage'
import { LogWeightPage } from '../features/body/LogWeightPage'
import { ActiveWorkoutPage } from '../features/training/ActiveWorkoutPage'
import { HomeRoute } from './HomeRoute'
import { RequireAuth } from './RequireAuth'

/** The app's pages. Exported separately so tests can mount them in a memory router. */
export const routes: RouteObject[] = [
  { path: '/login', element: <LoginPage /> },
  {
    path: '/',
    element: (
      <RequireAuth>
        <HomeRoute />
      </RequireAuth>
    ),
  },
  {
    path: '/body',
    element: (
      <RequireAuth>
        <BodyMetricsPage />
      </RequireAuth>
    ),
  },
  {
    path: '/body/log',
    element: (
      <RequireAuth>
        <LogWeightPage />
      </RequireAuth>
    ),
  },
  {
    path: '/workouts/:workoutId',
    element: (
      <RequireAuth>
        <ActiveWorkoutPage />
      </RequireAuth>
    ),
  },
  { path: '*', element: <Navigate to="/" replace /> },
]

const router = createBrowserRouter(routes)

export function App() {
  return <RouterProvider router={router} />
}
