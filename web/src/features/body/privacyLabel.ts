import type { VisibilityLevel } from '../today/types'

/** How a privacy level reads on a chip (FR-20). The levels build on each other: Friends includes the coach. */
export const VISIBILITY_LABELS: Record<VisibilityLevel, string> = {
  PRIVATE: 'Only you',
  COACH: 'Coach only',
  FRIENDS: 'Friends',
  PUBLIC: 'Public',
}
