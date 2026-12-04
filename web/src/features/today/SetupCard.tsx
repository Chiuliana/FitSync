import { Link } from 'react-router'
import { useProfile } from '../account/api'

/**
 * Shown on Today while the client has no profile (e.g. they skipped the onboarding): without it there is no calorie
 * target, and the progression engine does not know the goal (FR-03, FR-09, FR-12).
 */
export function SetupCard() {
  const profile = useProfile()
  if (profile.data !== null) {
    return null
  }
  return (
    <Link to="/onboarding" className="flex flex-col gap-1 rounded-[28px] border border-lime/50 bg-lime/10 p-4">
      <b className="text-[15px]">Finish setting up</b>
      <span className="text-sm text-olive-text">Your body data and goal give you a calorie target and the right progression ›</span>
    </Link>
  )
}
