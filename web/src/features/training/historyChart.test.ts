import { describe, expect, it } from 'vitest'
import { chartPoints } from './historyChart'

describe('the history chart', () => {
  it('spreads the sessions evenly, the highest value at the top', () => {
    expect(chartPoints([80, 90, 85], 228, 128)).toEqual([
      { x: 14, y: 114, value: 80 }, { x: 114, y: 14, value: 90 }, { x: 214, y: 64, value: 85 }])
  })

  it('puts one session, or equal values, in the middle', () => {
    expect(chartPoints([80], 200, 100)).toEqual([{ x: 100, y: 50, value: 80 }])
    expect(chartPoints([80, 80], 200, 100).map((point) => point.y)).toEqual([50, 50])
    expect(chartPoints([], 200, 100)).toEqual([])
  })
})
