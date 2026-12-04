/** Where each session's dot goes on the history chart: evenly spaced, the lowest value at the bottom. */
export interface ChartPoint {
  x: number
  y: number
  value: number
}

export function chartPoints(values: number[], width: number, height: number, padding = 14): ChartPoint[] {
  if (values.length === 0) {
    return []
  }
  const low = Math.min(...values)
  const high = Math.max(...values)
  const span = high - low || 1
  const step = values.length > 1 ? (width - 2 * padding) / (values.length - 1) : 0
  return values.map((value, index) => ({
    x: Math.round((values.length > 1 ? padding + index * step : width / 2) * 10) / 10,
    y: Math.round((high === low ? height / 2 : padding + (1 - (value - low) / span) * (height - 2 * padding)) * 10) / 10,
    value,
  }))
}
