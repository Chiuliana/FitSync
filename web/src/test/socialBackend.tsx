import { render } from '@testing-library/react'
import { createMemoryRouter, RouterProvider } from 'react-router'
import { routes } from '../app/App'
import { Providers } from '../app/Providers'
import type { Challenge, Friendship, Participant, UserProgress } from '../features/social/types'
import { addDays, localToday } from '../shared/dates'
import { fakeBackend, type Handler } from './fakeBackend'
import { clientToken } from './tokens'

/**
 * Ana's social world as the backend would answer it, for the Social and challenge screen tests: two friends (Dan
 * shares workouts with friends, Elena keeps them private), a request from Radu, and challenges a test can shape.
 */

/** The id in `clientToken()`: Ana, the signed-in client. */
export const ANA = '11111111-1111-1111-1111-111111111111'
export const DAN = 'user-dan'
export const ELENA = 'user-elena'
export const TODAY = localToday()

export const FRIENDS: Friendship[] = [
  { id: 'f1', friendId: DAN, friendEmail: 'dan@example.com', status: 'ACCEPTED', direction: 'SENT' },
  { id: 'f2', friendId: ELENA, friendEmail: 'elena@example.com', status: 'ACCEPTED', direction: 'RECEIVED' },
  { id: 'f3', friendId: 'user-radu', friendEmail: 'radu@example.com', status: 'PENDING', direction: 'RECEIVED' },
]

/** A workout completed at noon `daysAgo` days ago. */
function workout(daysAgo: number, volumeKg: number, personalRecords = 0) {
  const [year, month, date] = addDays(TODAY, -daysAgo).split('-').map(Number)
  return { id: `w${daysAgo}`, completedAt: new Date(year, month - 1, date, 12).toISOString(), volumeKg, personalRecords }
}

export function progress(userId: string, visible: boolean, workouts: { id: string; completedAt: string;
  volumeKg: number; personalRecords?: number }[]): UserProgress {
  return { userId, weight: { visible: false, latest: null }, workouts: { visible, recent: visible ? workouts : [] } }
}

/** Ana lifted 5 t this week; Dan 3 t this week and 4 t three weeks ago. */
export const ANA_PROGRESS = progress(ANA, true, [workout(1, 3000), workout(3, 2000)])
export const DAN_PROGRESS = progress(DAN, true, [workout(0, 3000, 2), workout(22, 4000, 1)])

export function participant(userId: string, email: string, part: Partial<Participant> = {}): Participant {
  return { userId, email, status: 'JOINED', workouts: 0, reachedGoal: false, ...part }
}

export function challenge(part: Partial<Challenge> = {}): Challenge {
  return {
    id: 'ch1', workouts: 12, days: 30, startDate: addDays(TODAY, -12), endDate: addDays(TODAY, 17), status: 'ACTIVE',
    creatorId: ANA,
    participants: [
      participant(ANA, 'ana@example.com', { workouts: 7 }),
      participant(DAN, 'dan@example.com', { workouts: 8 }),
    ],
    ...part,
  }
}

export function socialBackend(challenges: Challenge[], overrides: Record<string, Handler> = {}) {
  return fakeBackend({
    'GET /api/v1/friends': () => ({ status: 200, body: FRIENDS }),
    'GET /api/v1/challenges': () => ({ status: 200, body: challenges }),
    [`GET /api/v1/users/${ANA}/progress`]: () => ({ status: 200, body: ANA_PROGRESS }),
    [`GET /api/v1/users/${DAN}/progress`]: () => ({ status: 200, body: DAN_PROGRESS }),
    [`GET /api/v1/users/${ELENA}/progress`]: () => ({ status: 200, body: progress(ELENA, false, []) }),
    ...overrides,
  })
}

/** Signs Ana in and opens the app at `path`. */
export function renderAsAna(path: string, challenges: Challenge[], overrides: Record<string, Handler> = {}) {
  localStorage.setItem('fitsync.accessToken', clientToken())
  const requests = socialBackend(challenges, overrides)
  const router = createMemoryRouter(routes, { initialEntries: [path] })
  render(
    <Providers>
      <RouterProvider router={router} />
    </Providers>,
  )
  return { requests, router }
}
