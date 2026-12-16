/** The shapes of the Coaching answers, as the backend sends them (FR-17, FR-18). */

export type LinkStatus = 'PENDING' | 'ACTIVE' | 'DECLINED' | 'ENDED'

/** A coach–client link: `GET /api/v1/coach/clients` (the coach's side) and `GET /api/v1/me/coaches` (the client's). */
export interface CoachLink {
  id: string
  coachId: string
  coachEmail: string
  clientId: string
  clientEmail: string
  status: LinkStatus
  invitedAt: string
  /** When the client accepted or declined; null while pending. */
  respondedAt: string | null
  /** When the coach or the client ended the coaching; null unless they did. */
  endedAt: string | null
}

/** `GET /api/v1/coach/clients/{clientId}/progress`: what the coach sees of one client. */
export interface ClientProgress {
  clientId: string
  bodyWeight: { date: string; kg: number; average7dKg: number } | null
  workoutsLast7Days: number
  /** The newest first. */
  recentWorkouts: { id: string; completedAt: string }[]
  suggestionsToReview: number
}

export type SuggestionReason = 'INCREASE' | 'HOLD' | 'DELOAD' | 'TOO_HARD'

/** One entry of `GET /api/v1/coach/suggestions`, and the answer of a review. */
export interface ClientSuggestion {
  id: string
  clientId: string
  clientEmail: string
  exerciseId: string
  exerciseName: string
  proposedWeightKg: number
  proposedReps: number
  reason: SuggestionReason
  /** PROPOSED while it waits; APPROVED, MODIFIED or BLOCKED after the review. */
  status: string
  weightKg: number | null
  targetReps: number | null
}

export type Review =
  | { decision: 'APPROVE' }
  | { decision: 'BLOCK' }
  | { decision: 'MODIFY'; weightKg: number; targetReps: number }

/** One entry of `GET /api/v1/coach/templates` (FR-17). */
export interface PlanTemplateSummary {
  id: string
  name: string
  createdAt: string
  weeks: number
}

/** `GET /api/v1/coach/templates/{id}`: weeks of training days with a prescription per exercise. */
export interface PlanTemplate {
  id: string
  name: string
  createdAt: string
  weeks: { id: string; number: number; days: { id: string; name: string; exercises: PlanExercise[] }[] }[]
}

export interface PlanExercise {
  /** This exercise's place in this plan, the key of a change when the plan is assigned. */
  id: string
  exerciseId: string
  sets: number
  minReps: number
  maxReps: number
}
