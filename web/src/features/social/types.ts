/** The shapes of the Social answers, as the backend sends them (FR-19, FR-20, FR-22). */

/** One entry of `GET /api/v1/friends`: a friend or a request, sent or received. */
export interface Friendship {
  id: string
  friendId: string
  friendEmail: string
  status: 'PENDING' | 'ACCEPTED' | 'REJECTED'
  direction: 'SENT' | 'RECEIVED'
}

/** `GET /api/v1/users/{id}/progress` (FR-20): each part only when the owner's privacy settings allow it. */
export interface UserProgress {
  userId: string
  weight: { visible: boolean; latest: { date: string; kg: number; average7dKg: number } | null }
  /** The workouts of the last 30 days, the newest first. */
  workouts: { visible: boolean; recent: { id: string; completedAt: string; volumeKg: number; personalRecords?: number }[] }
}

export type ChallengeStatus = 'DRAFT' | 'INVITING' | 'ACTIVE' | 'FINISHED' | 'CANCELLED'

/** One entry of `GET /api/v1/challenges` (FR-22); the life cycle is the backend's State pattern. */
export interface Challenge {
  id: string
  workouts: number
  days: number
  startDate: string
  endDate: string
  status: ChallengeStatus
  creatorId: string
  /** The creator first, then the others in the order they were invited. */
  participants: Participant[]
}

export interface Participant {
  userId: string
  email: string
  status: 'INVITED' | 'JOINED'
  workouts: number
  reachedGoal: boolean
}
