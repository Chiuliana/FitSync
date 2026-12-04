import { Link } from 'react-router'
import { CalorieRing } from './CalorieRing'
import type { DailyTarget, Dashboard } from './types'

interface CaloriesCardProps {
  nutrition: Dashboard['nutrition']
  /** The macro targets; null before the client set a target. */
  target: DailyTarget | null
}

/**
 * The tall Calories card (ui-design canvas: Dashboard): the ring with the calories left (FR-26) and protein and
 * carbs against their targets (FR-12, FR-13). Without a target the macros are plain grams. It leads to Nutrition.
 */
export function CaloriesCard({ nutrition, target }: CaloriesCardProps) {
  return (
    <section aria-labelledby="calories-title" className="row-span-2 flex flex-col gap-3 rounded-[28px] bg-surface p-4">
      <h2 id="calories-title" className="text-[13px] font-normal text-muted">
        Calories
      </h2>
      <CalorieRing eaten={nutrition.kcal} target={nutrition.targetKcal} remaining={nutrition.remainingKcal} />
      <dl className="flex flex-col gap-1.5 text-[11px] text-muted">
        <Macro label="Protein" grams={nutrition.proteinG} target={target?.proteinG ?? null} barClass="bg-lime" />
        <Macro label="Carbs" grams={nutrition.carbsG} target={target?.carbsG ?? null} barClass="bg-chalk" />
      </dl>
      <Link to="/nutrition" className="mt-auto text-xs font-semibold text-lime">Log food ›</Link>
    </section>
  )
}

function Macro({ label, grams, target, barClass }: { label: string; grams: number; target: number | null;
  barClass: string }) {
  const eaten = Math.round(grams)
  return (
    <>
      <div className="flex justify-between">
        <dt>{label}</dt>
        <dd className="text-chalk tabular-nums">{target ? `${eaten} / ${target} g` : `${eaten} g`}</dd>
      </div>
      {target ? (
        <div
          role="progressbar"
          aria-label={label}
          aria-valuemin={0}
          aria-valuemax={target}
          aria-valuenow={eaten}
          className="h-1 rounded-full bg-line"
        >
          <div className={`h-1 rounded-full ${barClass}`} style={{ width: `${Math.min(100, (eaten / target) * 100)}%` }} />
        </div>
      ) : null}
    </>
  )
}
