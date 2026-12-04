import { createBrowserRouter, Navigate, RouterProvider, type RouteObject } from 'react-router'
import { NotificationsPage } from '../features/account/NotificationsPage'
import { OnboardingPage } from '../features/account/OnboardingPage'
import { PrivacyPage } from '../features/account/PrivacyPage'
import { ProfilePage } from '../features/account/ProfilePage'
import { RegisterPage } from '../features/account/RegisterPage'
import { LoginPage } from '../features/auth/LoginPage'
import { BodyMetricsPage } from '../features/body/BodyMetricsPage'
import { LogWeightPage } from '../features/body/LogWeightPage'
import { ChallengeDetailPage } from '../features/social/ChallengeDetailPage'
import { CreateChallengePage } from '../features/social/CreateChallengePage'
import { FoodDetailPage } from '../features/nutrition/FoodDetailPage'
import { FoodSearchPage } from '../features/nutrition/FoodSearchPage'
import { NutritionPage } from '../features/nutrition/NutritionPage'
import { RecipeBuilderPage } from '../features/nutrition/RecipeBuilderPage'
import { ReportPage } from '../features/reports/ReportPage'
import { FriendProfilePage } from '../features/social/FriendProfilePage'
import { SocialPage } from '../features/social/SocialPage'
import { ActiveWorkoutPage } from '../features/training/ActiveWorkoutPage'
import { ExerciseDetailPage } from '../features/training/ExerciseDetailPage'
import { ExerciseHistoryPage } from '../features/training/ExerciseHistoryPage'
import { ExerciseLibraryPage } from '../features/training/ExerciseLibraryPage'
import { WorkoutHistoryPage } from '../features/training/WorkoutHistoryPage'
import { WorkoutsPage } from '../features/training/WorkoutsPage'
import { CoachReportPage } from '../features/coach/CoachReportPage'
import { PlanBuilderPage } from '../features/coach/PlanBuilderPage'
import { PlanTemplatesPage } from '../features/coach/PlanTemplatesPage'
import { HomeRoute } from './HomeRoute'
import { AdminUsersPage } from '../features/admin/AdminUsersPage'
import { RequireAuth } from './RequireAuth'

/** The app's pages. Exported separately so tests can mount them in a memory router. */
export const routes: RouteObject[] = [
  { path: '/login', element: <LoginPage /> },
  { path: '/register', element: <RegisterPage /> },
  ...[
    { path: '/onboarding', page: <OnboardingPage /> },
    { path: '/me', page: <ProfilePage /> },
    { path: '/me/privacy', page: <PrivacyPage /> },
    { path: '/me/reports', page: <ReportPage /> },
    { path: '/social/friends/:friendId', page: <FriendProfilePage /> },
    { path: '/notifications', page: <NotificationsPage /> },
    { path: '/train', page: <WorkoutsPage /> },
    { path: '/train/history', page: <WorkoutHistoryPage /> },
    { path: '/admin/users', page: <AdminUsersPage /> },
    { path: '/coach/templates', page: <PlanTemplatesPage /> },
    { path: '/coach/templates/new', page: <PlanBuilderPage /> },
    { path: '/coach/reports', page: <CoachReportPage /> },
    { path: '/nutrition', page: <NutritionPage /> },
    { path: '/nutrition/add', page: <FoodSearchPage /> },
    { path: '/nutrition/item', page: <FoodDetailPage /> },
    { path: '/nutrition/recipes/new', page: <RecipeBuilderPage /> },
    { path: '/exercises', page: <ExerciseLibraryPage /> },
    { path: '/exercises/:exerciseId', page: <ExerciseDetailPage /> },
    { path: '/exercises/:exerciseId/history', page: <ExerciseHistoryPage /> },
  ].map(({ path, page }) => ({ path, element: <RequireAuth>{page}</RequireAuth> })),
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
    path: '/social',
    element: (
      <RequireAuth>
        <SocialPage />
      </RequireAuth>
    ),
  },
  {
    path: '/challenges/new',
    element: (
      <RequireAuth>
        <CreateChallengePage />
      </RequireAuth>
    ),
  },
  {
    path: '/challenges/:challengeId',
    element: (
      <RequireAuth>
        <ChallengeDetailPage />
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
