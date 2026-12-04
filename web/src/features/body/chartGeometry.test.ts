import { describe, expect, it } from 'vitest'
import { weightChart } from './chartGeometry'
import type { WeightDay } from '../today/types'

const BOX = { width: 110, height: 60, padding: 5 }

function day(date: string, kg: number | null, average7dKg: number | null): WeightDay {
  return { date, kg, average7dKg }
}

describe('the weight chart', () => {
  it('puts a dot on each weigh-in and draws the average across the days', () => {
    const chart = weightChart([
      day('2026-12-01', 80, 80),
      day('2026-12-02', null, 80),
      day('2026-12-03', 79, 79.5),
    ], BOX)!

    expect(chart.minKg).toBe(78.5)                                // 79 − 0.5, on a half kilogram
    expect(chart.maxKg).toBe(80.5)
    expect(chart.dots).toEqual([
      { x: 5, y: 17.5, date: '2026-12-01', kg: 80 },               // 50 px tall plot: 0.5 kg below the top
      { x: 105, y: 42.5, date: '2026-12-03', kg: 79 },
    ])
    expect(chart.averagePath).toBe('M 5 17.5 L 55 17.5 L 105 30')
  })

  it('breaks the line where there is no average', () => {
    const chart = weightChart([
      day('2026-12-01', 80, 80),
      day('2026-12-02', null, null),
      day('2026-12-03', 80, 80),
    ], BOX)!

    expect(chart.averagePath).toBe('M 5 30 M 105 30')
  })

  it('centres a single day, and has nothing to draw without any weight', () => {
    expect(weightChart([day('2026-12-01', 80, 80)], BOX)!.dots[0].x).toBe(55)
    expect(weightChart([day('2026-12-01', null, null)], BOX)).toBeNull()
    expect(weightChart([], BOX)).toBeNull()
  })

  it('keeps room on the left for the weight labels', () => {
    const chart = weightChart([day('2026-12-01', 80, 80), day('2026-12-02', 79, 79.5)], { ...BOX, left: 25 })!

    expect(chart.dots.map((dot) => dot.x)).toEqual([25, 105])
  })
})
