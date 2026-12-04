import type { Dashboard } from './types'

const SEGMENTS = 5

/** Water against the daily target (ui-design canvas: Dashboard; FR-13), as five segments that fill up. */
export function WaterCard({ nutrition }: { nutrition: Dashboard['nutrition'] }) {
  const { waterMl, targetWaterMl } = nutrition
  const filled = targetWaterMl ? Math.min(SEGMENTS, Math.round((waterMl / targetWaterMl) * SEGMENTS)) : 0
  return (
    <section aria-labelledby="water-title" className="flex flex-col gap-2 rounded-[28px] bg-surface p-4">
      <h2 id="water-title" className="text-[13px] font-normal text-muted">
        Water
      </h2>
      <p className="font-display text-[22px] font-bold tabular-nums">
        {litres(waterMl)}
        <span className="text-[13px] font-medium text-muted">{targetWaterMl ? ` / ${litres(targetWaterMl)} L` : ' L'}</span>
      </p>
      {targetWaterMl ? (
        <div
          role="progressbar"
          aria-label="Water"
          aria-valuemin={0}
          aria-valuemax={targetWaterMl}
          aria-valuenow={waterMl}
          className="flex gap-1"
        >
          {Array.from({ length: SEGMENTS }, (_, index) => (
            <span key={index} className={`h-[18px] flex-1 rounded-md ${index < filled ? 'bg-pulse' : 'bg-line'}`} />
          ))}
        </div>
      ) : null}
    </section>
  )
}

/** 1250 → "1.25", 2000 → "2". */
function litres(ml: number): string {
  return String(Math.round(ml / 10) / 100)
}
