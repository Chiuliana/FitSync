import { useState } from 'react'
import { Link } from 'react-router'
import { ClientLayout } from '../../app/ClientLayout'
import { localToday, shortDay } from '../../shared/dates'
import { BackIcon } from '../../shared/ui/icons'
import { useDashboard, usePrivacy, useWeightHistory } from '../today/api'
import type { WeightDay } from '../today/types'
import { VISIBILITY_LABELS } from './privacyLabel'
import { latestByPart, useMeasurements } from './measurements'
import { WeightChart } from './WeightChart'

/** The periods of the chart; the backend gives at most 366 days at a time. */
const RANGES = [
  { label: '7D', days: 7, name: '7 days' },
  { label: '30D', days: 30, name: '30 days' },
  { label: '90D', days: 90, name: '90 days' },
  { label: '1Y', days: 365, name: 'year' },
] as const

/**
 * Body metrics (ui-design canvas: BodyMetrics; FR-14, FR-15): the 7-day average, how it changed over the period, the
 * chart with a period switch, and the way to log today's weight. The chip on top says who may see the weight (FR-20).
 * The latest measurement of each part with its change (FR-14). Progress photos are Media, future work.
 */
export function BodyMetricsPage() {
  const today = localToday()
  const [range, setRange] = useState<(typeof RANGES)[number]>(RANGES[1])
  const dashboard = useDashboard(today)
  const history = useWeightHistory(today, range.days)
  const privacy = usePrivacy()
  const weight = dashboard.data?.weight ?? null
  const change = history.data ? averageChange(history.data.days) : null

  return (
    <ClientLayout>
      <header className="flex items-center gap-3">
        <Link to="/" aria-label="Back" className="flex size-11 items-center justify-center rounded-full bg-surface text-chalk">
          <BackIcon size={18} />
        </Link>
        <h1 className="font-display flex-1 text-2xl font-bold">Body metrics</h1>
        {privacy.data && (
          <span className="inline-flex h-8 items-center rounded-full bg-line px-3 text-xs">
            <span className="sr-only">Weight visible to: </span>
            {VISIBILITY_LABELS[privacy.data.visibility.WEIGHT]}
          </span>
        )}
      </header>

      <div className="flex items-end justify-between">
        <div className="flex flex-col gap-0.5">
          <span className="text-[13px] text-muted">7-day average</span>
          <span className="font-display text-[56px] leading-[0.95] font-extrabold tracking-[-0.03em] tabular-nums">
            {weight ? weight.average7dKg : '–'}
            <span className="text-xl font-semibold text-muted"> kg</span>
          </span>
        </div>
        <div className="flex flex-col items-end gap-1.5">
          {change !== null && (
            <span className="inline-flex h-7 items-center rounded-full bg-lime/14 px-2.5 text-xs font-semibold text-lime">
              {change > 0 ? '+' : ''}
              {change} kg / {range.name}
            </span>
          )}
          {weight && (
            <span className="text-xs text-muted">
              {weight.date === today ? 'Today' : `Last ${shortDay(weight.date)}`} {weight.kg} kg
            </span>
          )}
        </div>
      </div>

      <section aria-label="Weight chart" className="flex flex-col gap-2.5 rounded-[28px] bg-surface p-3.5">
        <div className="flex gap-1.5" role="group" aria-label="Period">
          {RANGES.map((option) => (
            <button
              key={option.label}
              type="button"
              aria-pressed={option === range}
              onClick={() => setRange(option)}
              className={`h-[30px] rounded-full px-3 text-xs ${
                option === range ? 'bg-chalk font-semibold text-ground' : 'bg-line text-chalk'
              }`}
            >
              {option.label}
            </button>
          ))}
        </div>
        {history.isError ? (
          <p role="alert" className="text-sm text-danger">
            {history.error.message}
          </p>
        ) : history.data ? (
          <WeightChart days={history.data.days} today={today} />
        ) : (
          <p className="py-10 text-center text-sm text-muted">Loading the chart…</p>
        )}
      </section>

      <Measurements />

      <Link
        to="/body/log"
        className="flex h-[52px] items-center justify-center rounded-full bg-lime text-[15px] font-semibold text-ground"
      >
        Log weight
      </Link>
    </ClientLayout>
  )
}

/** The 7-day average at the end of the period minus the one at its start, or null with fewer than two. */
function averageChange(days: WeightDay[]): number | null {
  const averages = days.map((day) => day.average7dKg).filter((kg): kg is number => kg !== null)
  if (averages.length < 2) {
    return null
  }
  return Math.round((averages[averages.length - 1] - averages[0]) * 10) / 10
}

/** The latest value of each part and its change since the measurement before (FR-14). */
function Measurements() {
  const measurements = useMeasurements()
  const latest = measurements.data ? latestByPart(measurements.data) : []
  return (
    <section aria-labelledby="body-measurements-title" className="flex flex-col gap-2 rounded-[28px] bg-surface p-3.5">
      <div className="flex items-center justify-between">
        <h2 id="body-measurements-title" className="text-[15px] font-semibold">Measurements</h2>
        <Link to="/body/log" className="text-sm font-semibold text-lime">Add measurement</Link>
      </div>
      {measurements.isError && <p role="alert" className="text-sm text-danger">{measurements.error.message}</p>}
      {measurements.data && latest.length === 0 && (
        <p className="text-sm text-muted">No measurements yet. Add your waist, chest, arm or thigh when you log your weight.</p>
      )}
      {latest.length > 0 && (
        <ul aria-label="Latest measurements" className="grid grid-cols-2 gap-2">
          {latest.map((part) => (
            <li key={part.key} className="flex flex-col gap-0.5 rounded-[18px] bg-surface-2 px-3 py-2.5">
              <span className="text-xs text-muted">{part.label}</span>
              <span className="flex items-baseline gap-2">
                <b className="font-display text-lg">{part.cm} cm</b>
                {part.change !== null && part.change !== 0 && (
                  <span className={`text-xs ${part.change < 0 ? 'text-lime' : 'text-muted'}`}>
                    {part.change > 0 ? '+' : '−'}{Math.abs(part.change).toFixed(1)}
                  </span>
                )}
              </span>
              <span className="text-[11px] text-muted">{shortDay(part.date)}</span>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
