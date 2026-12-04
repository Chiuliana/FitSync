interface CalorieRingProps {
  eaten: number
  /** Null without a target: the ring stays empty. */
  target: number | null
  /** Negative when the target was passed; null without a target. */
  remaining: number | null
}

const SIZE = 120
const STROKE = 12
const RADIUS = 50
const CIRCUMFERENCE = 2 * Math.PI * RADIUS

/**
 * Calories as a ring that fills up to the target, with what is left in the middle (ui-design canvas: Dashboard).
 * Over the target the ring is full and white, and the middle says how much over; without a target it shows what was eaten.
 */
export function CalorieRing({ eaten, target, remaining }: CalorieRingProps) {
  const share = target ? Math.min(eaten / target, 1) : 0
  const eatenKcal = Math.round(eaten)
  const [value, unit] =
    remaining === null ? [eatenKcal, 'kcal eaten'] : remaining >= 0 ? [remaining, 'kcal left'] : [-remaining, 'kcal over']
  return (
    <div className="relative size-[120px] self-center">
      <svg
        width={SIZE}
        height={SIZE}
        viewBox={`0 0 ${SIZE} ${SIZE}`}
        role="img"
        aria-label={target ? `${eatenKcal} of ${target} kcal eaten` : `${eatenKcal} kcal eaten`}
      >
        <circle cx={SIZE / 2} cy={SIZE / 2} r={RADIUS} fill="none" strokeWidth={STROKE} className="stroke-line" />
        <circle
          cx={SIZE / 2}
          cy={SIZE / 2}
          r={RADIUS}
          fill="none"
          strokeWidth={STROKE}
          strokeLinecap="round"
          strokeDasharray={`${CIRCUMFERENCE * share} ${CIRCUMFERENCE}`}
          transform={`rotate(-90 ${SIZE / 2} ${SIZE / 2})`}
          className={remaining !== null && remaining < 0 ? 'stroke-chalk' : 'stroke-lime'}
        />
      </svg>
      <div className="absolute inset-0 flex flex-col items-center justify-center" aria-hidden="true">
        <b className="font-display text-2xl tabular-nums">{value}</b>
        <span className="text-[11px] text-muted">{unit}</span>
      </div>
    </div>
  )
}
