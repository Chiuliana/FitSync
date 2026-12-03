import { createBrowserRouter, Navigate, RouterProvider, type RouteObject } from 'react-router'
import { LoginPage } from '../features/auth/LoginPage'
import { ActiveWorkoutPage } from '../features/training/ActiveWorkoutPage'
import { HomePage } from '../features/training/HomePage'
import { RequireAuth } from './RequireAuth'

/** The app's pages. Exported separately so tests can mount them in a memory router. */
export const routes: RouteObject[] = [
  { path: '/login', element: <LoginPage /> },
  {
    path: '/',
    element: (
      <RequireAuth>
        <HomePage />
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
