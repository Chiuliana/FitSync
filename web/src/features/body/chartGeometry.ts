import type { WeightDay } from '../today/types'

/**
 * The geometry of the weight chart, apart from drawing it, so it can be tested with plain numbers: a dot for each
 * weigh-in, and the 7-day average as a line that breaks where there is no average (FR-15).
 */

export interface ChartBox {
  width: number
  height: number
  /** Space kept free around the plot, for the dots' radius. */
  padding: number
  /** Space kept free on the left instead, for the weight labels; `padding` when not given. */
  left?: number
}

export interface WeightChartGeometry {
  dots: { x: number; y: number; date: string; kg: number }[]
  /** An SVG path ("M x y L x y …"); a new "M" starts after each gap. Empty without any average. */
  averagePath: string
  /** The weights at the bottom and top of the plot. */
  minKg: number
  maxKg: number
}

/** Kept above and below the lightest and heaviest values, so the line never touches the edge. */
const MARGIN_KG = 0.5

export function weightChart(days: WeightDay[], box: ChartBox): WeightChartGeometry | null {
  const values = days.flatMap((day) => [day.kg, day.average7dKg]).filter((value): value is number => value !== null)
  if (values.length === 0) {
    return null
  }
  const minKg = Math.floor((Math.min(...values) - MARGIN_KG) * 2) / 2
  const maxKg = Math.ceil((Math.max(...values) + MARGIN_KG) * 2) / 2
  const left = box.left ?? box.padding
  const plotWidth = box.width - left - box.padding
  const plotHeight = box.height - 2 * box.padding
  const x = (index: number) => left + (days.length === 1 ? plotWidth / 2 : (index * plotWidth) / (days.length - 1))
  const y = (kg: number) => box.padding + ((maxKg - kg) * plotHeight) / (maxKg - minKg)
  const round = (value: number) => Math.round(value * 10) / 10

  const dots = days.flatMap((day, index) =>
    day.kg === null ? [] : [{ x: round(x(index)), y: round(y(day.kg)), date: day.date, kg: day.kg }],
  )
  let averagePath = ''
  let drawing = false
  days.forEach((day, index) => {
    if (day.average7dKg === null) {
      drawing = false
      return
    }
    averagePath += `${averagePath ? ' ' : ''}${drawing ? 'L' : 'M'} ${round(x(index))} ${round(y(day.average7dKg))}`
    drawing = true
  })
  return { dots, averagePath, minKg, maxKg }
}
