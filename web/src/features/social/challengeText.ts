import type { Challenge, ChallengeStatus } from './types'

/** "12 workouts in 30 days": a challenge's name is its goal. */
export function challengeTitle(challenge: Challenge): string {
  return `${challenge.workouts} ${challenge.workouts === 1 ? 'workout' : 'workouts'} in ${challenge.days} ${
    challenge.days === 1 ? 'day' : 'days'}`
}

export const STATUS_LABELS: Record<ChallengeStatus, string> = {
  DRAFT: 'Draft',
  INVITING: 'Inviting',
  ACTIVE: 'Active',
  FINISHED: 'Finished',
  CANCELLED: 'Cancelled',
}

/**
 * The leaderboard: those who joined, the most workouts first (ties keep the backend's order: the creator first),
 * then those still invited.
 */
export function leaderboard(challenge: Challenge) {
  const joined = challenge.participants.filter((participant) => participant.status === 'JOINED')
    .sort((a, b) => b.workouts - a.workouts)
  const invited = challenge.participants.filter((participant) => participant.status === 'INVITED')
  return { joined, invited }
}
