import { shortDay } from '../../shared/dates'
import type { WeightDay } from '../today/types'
import { weightChart } from './chartGeometry'

const BOX = { width: 330, height: 150, padding: 8, left: 34 }

/**
 * The weight chart of Body metrics (ui-design canvas; FR-15): a grey dot for each weigh-in, the 7-day average as the
 * lime line (steadier than one weigh-in), and today's weigh-in as a bigger white dot. Three dashed lines carry the
 * weights. Drawn as plain SVG: one line and some dots do not need a chart library.
 */
export function WeightChart({ days, today }: { days: WeightDay[]; today: string }) {
  const chart = weightChart(days, BOX)
  if (!chart) {
    return <p className="py-10 text-center text-sm text-muted">No weigh-ins in this period.</p>
  }
  const first = days[0]
  const last = days[days.length - 1]
  const plotHeight = BOX.height - 2 * BOX.padding
  const midKg = (chart.minKg + chart.maxKg) / 2
  const gridlines = [
    { kg: chart.maxKg, y: BOX.padding },
    { kg: midKg, y: BOX.padding + plotHeight / 2 },
    { kg: chart.minKg, y: BOX.height - BOX.padding },
  ]
  const todayDot = chart.dots.find((dot) => dot.date === today)
  return (
    <figure className="flex flex-col gap-2.5">
      <svg
        viewBox={`0 0 ${BOX.width} ${BOX.height}`}
        className="w-full"
        role="img"
        aria-label={`Weight from ${shortDay(first.date)} to ${shortDay(last.date)}: ${chart.dots.length} weigh-ins, between ${chart.minKg} and ${chart.maxKg} kg`}
      >
        {gridlines.map((line) => (
          <g key={line.y}>
            <line x1={0} x2={BOX.width} y1={line.y} y2={line.y} className="stroke-line" strokeDasharray="3 4" />
            <text x={0} y={line.y - 4} fontSize={10} className="fill-muted">
              {Number(line.kg.toFixed(2))}
            </text>
          </g>
        ))}
        {chart.dots.map((dot) => (
          <circle key={dot.date} cx={dot.x} cy={dot.y} r={3} className="fill-[#7c7c74]">
            <title>{`${shortDay(dot.date)}: ${dot.kg} kg`}</title>
          </circle>
        ))}
        {chart.averagePath && (
          <path d={chart.averagePath} fill="none" strokeWidth={3} strokeLinecap="round" strokeLinejoin="round"
            className="stroke-lime" data-testid="average-line" />
        )}
        {todayDot && (
          <circle cx={todayDot.x} cy={todayDot.y} r={6} strokeWidth={2} className="fill-chalk stroke-surface"
            data-testid="today-dot" />
        )}
      </svg>
      <figcaption className="flex gap-3.5 text-[11px] text-muted">
        <span className="inline-flex items-center gap-1.5"><span className="size-2 rounded-full bg-[#7c7c74]" />Daily</span>
        <span className="inline-flex items-center gap-1.5"><span className="h-[3px] w-3.5 rounded-sm bg-lime" />7-day average</span>
        <span className="inline-flex items-center gap-1.5"><span className="size-2 rounded-full bg-chalk" />Today</span>
      </figcaption>
    </figure>
  )
}
