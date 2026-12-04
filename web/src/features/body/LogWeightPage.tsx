import { useState } from 'react'
import { Link, useNavigate } from 'react-router'
import { ClientLayout } from '../../app/ClientLayout'
import { daysBetween, localToday, shortDay } from '../../shared/dates'
import { CloseIcon, LockIcon } from '../../shared/ui/icons'
import { useDashboard, useLogWeight, usePrivacy, useWeightHistory } from '../today/api'
import type { WeightDay } from '../today/types'
import { PARTS, useLogMeasurement, type Part } from './measurements'
import { VISIBILITY_LABELS } from './privacyLabel'

/** Where the stepper starts when the client never weighed in. */
const FIRST_WEIGHT_KG = 70

/**
 * Log weight (ui-design canvas: LogBodyMetrics; FR-14): a full screen with big − and + buttons in 0.1 kg steps, the
 * change since the previous weigh-in, and who may see the weight (FR-20). Logging again the same day corrects it.
 * Optional measurements (waist, chest, arm, thigh) are saved with it. The progress photo is Media, future work.
 */
export function LogWeightPage() {
  const today = localToday()
  const dashboard = useDashboard(today)
  return (
    <ClientLayout nav={false}>
      <header className="flex items-center gap-3">
        <Link to="/body" aria-label="Close" className="flex size-11 items-center justify-center rounded-full bg-surface text-chalk">
          <CloseIcon size={18} />
        </Link>
        <h1 className="font-display flex-1 text-2xl font-bold">Log weight</h1>
        <span className="inline-flex h-9 items-center rounded-full bg-surface px-3.5 text-[13px]">Today</span>
      </header>
      {dashboard.isPending ? (
        <p className="text-muted">Loading…</p>
      ) : (
        // Starts from the latest weigh-in, so most days need only a tap or two.
        <WeightForm today={today} startKg={dashboard.data?.weight?.kg ?? FIRST_WEIGHT_KG} />
      )}
    </ClientLayout>
  )
}

function WeightForm({ today, startKg }: { today: string; startKg: number }) {
  // Tenths of a kilogram, so 0.1 steps add up exactly (0.1 + 0.2 is not 0.3 in floating point).
  const [tenths, setTenths] = useState(Math.round(startKg * 10))
  const log = useLogWeight()
  const logMeasurement = useLogMeasurement()
  const [parts, setParts] = useState<Partial<Record<Part, string>>>({})
  const history = useWeightHistory(today, 30)
  const privacy = usePrivacy()
  const navigate = useNavigate()
  const kg = tenths / 10
  const previous = history.data ? previousWeighIn(history.data.days, today) : null
  const delta = previous ? Math.round((kg - previous.kg) * 10) / 10 : null

  return (
    <>
      <section
        aria-label="Body weight"
        className="flex flex-col items-center gap-2.5 rounded-[32px] bg-[radial-gradient(90%_100%_at_50%_100%,#233d0d_0%,#17181b_70%)] px-3.5 py-5"
      >
        <span className="text-[13px] text-muted">Body weight</span>
        <div className="flex items-center gap-[18px]">
          <button
            type="button"
            aria-label="Decrease weight"
            disabled={log.isPending}
            onClick={() => setTenths((value) => Math.max(1, value - 1))}
            className="size-14 rounded-full bg-line text-[22px] text-chalk disabled:opacity-40"
          >
            −
          </button>
          <span className="flex items-baseline gap-1.5">
            <output aria-label="Weight" className="font-display text-[64px] leading-none font-extrabold tracking-[-0.03em] tabular-nums">
              {kg.toFixed(1)}
            </output>
            <span className="text-base text-muted">kg</span>
          </span>
          <button
            type="button"
            aria-label="Increase weight"
            disabled={log.isPending}
            onClick={() => setTenths((value) => value + 1)}
            className="size-14 rounded-full bg-line text-[22px] text-chalk disabled:opacity-40"
          >
            +
          </button>
        </div>
        {previous && delta !== null && (
          <span
            className="inline-flex h-7 items-center rounded-full bg-lime/12 px-3 text-xs font-semibold text-lime"
          >
            {delta > 0 ? '+' : ''}
            {delta.toFixed(1)} kg vs {daysBetween(previous.date, today) === 1 ? 'yesterday' : shortDay(previous.date)}
          </span>
        )}
      </section>

      <section aria-labelledby="measurements-title" className="flex flex-col gap-2.5 rounded-[28px] bg-surface p-3.5">
        <div className="flex items-baseline justify-between">
          <h2 id="measurements-title" className="text-[15px] font-semibold">Measurements</h2>
          <span className="text-xs text-muted">optional · cm</span>
        </div>
        <div className="grid grid-cols-2 gap-2">
          {PARTS.map((part) => (
            <label key={part.key} className="flex flex-col gap-1 rounded-[18px] bg-surface-2 px-3 py-2 text-xs text-muted">
              {part.label}
              <input type="number" inputMode="decimal" step="0.1" min="10" max="300" value={parts[part.key] ?? ''}
                onChange={(event) => setParts({ ...parts, [part.key]: event.target.value })}
                className="bg-transparent text-lg font-semibold text-chalk outline-none" placeholder="—" />
            </label>
          ))}
        </div>
      </section>

      {privacy.data && (
        <p className="flex items-center gap-2 rounded-[22px] bg-surface p-3.5 text-[13px]">
          <span className="text-lime">
            <LockIcon size={16} />
          </span>
          Weight visible to: {VISIBILITY_LABELS[privacy.data.visibility.WEIGHT]}
        </p>
      )}

      {(log.error ?? logMeasurement.error) && (
        <p role="alert" className="text-sm text-danger">
          {(log.error ?? logMeasurement.error)!.message}
        </p>
      )}
      <button
        type="button"
        disabled={log.isPending || logMeasurement.isPending}
        onClick={() => log.mutate({ date: today, kg }, {
          onSuccess: () => {
            const given = Object.fromEntries(Object.entries(parts)
              .filter(([, value]) => value !== undefined && value.trim() !== '')
              .map(([key, value]) => [key, Number(value)]))
            if (Object.keys(given).length === 0) {
              navigate('/body')
            } else {
              logMeasurement.mutate({ date: today, ...given }, { onSuccess: () => navigate('/body') })
            }
          },
        })}
        className="mt-auto h-[58px] rounded-full bg-lime text-base font-bold text-ground disabled:opacity-60"
      >
        Save
      </button>
    </>
  )
}

/** The latest weigh-in before today: what the new weight is compared with. */
function previousWeighIn(days: WeightDay[], today: string): { date: string; kg: number } | null {
  for (let index = days.length - 1; index >= 0; index--) {
    const day = days[index]
    if (day.date < today && day.kg !== null) {
      return { date: day.date, kg: day.kg }
    }
  }
  return null
}
