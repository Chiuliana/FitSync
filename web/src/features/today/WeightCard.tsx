import { Link } from 'react-router'
import { weightChart } from '../body/chartGeometry'
import { useWeightHistory } from './api'
import type { Dashboard } from './types'

const SPARK = { width: 140, height: 22, padding: 2 }

/**
 * The small Weight card (ui-design canvas: Dashboard): the 7-day average (FR-26) and a sparkline of the last 30 days
 * (FR-15). It opens Body metrics, where the full chart and logging are.
 */
export function WeightCard({ weight, today }: { weight: Dashboard['weight']; today: string }) {
  const history = useWeightHistory(today, 30)
  const spark = history.data ? weightChart(history.data.days, SPARK) : null
  return (
    <Link to="/body" className="flex flex-col gap-1.5 rounded-[28px] bg-surface p-4 text-chalk">
      <span className="text-[13px] text-muted">Weight · 7-day avg</span>
      {weight ? (
        <span className="font-display text-[22px] font-bold tabular-nums">
          {weight.average7dKg}
          <span className="text-[13px] font-medium text-muted"> kg</span>
        </span>
      ) : (
        <span className="text-[13px] font-semibold text-lime">Weigh in ›</span>
      )}
      {spark?.averagePath && (
        <svg width="100%" height={SPARK.height} viewBox={`0 0 ${SPARK.width} ${SPARK.height}`} preserveAspectRatio="none"
          aria-hidden="true">
          <path d={spark.averagePath} fill="none" strokeWidth={2} strokeLinecap="round" className="stroke-lime"
            data-testid="sparkline" />
        </svg>
      )}
    </Link>
  )
}
