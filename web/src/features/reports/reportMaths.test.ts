import { describe, expect, it } from 'vitest'
import { barPercent, changePercent, litres, onTrack, signedKg, volume } from './reportMaths'

describe('the report maths', () => {
  it('writes volume in tonnes from a tonne, and the change against the period before', () => {
    expect(volume(20600)).toBe('20.6 t')
    expect(volume(850)).toBe('850 kg')
    expect(changePercent(20600, 19074)).toBe(8)
    expect(changePercent(5000, 0)).toBeNull()
  })

  it('writes signed kilos and litres', () => {
    expect(signedKg(0.15)).toBe('+0.15 kg')
    expect(signedKg(-0.4)).toBe('−0.4 kg')
    expect(signedKg(0)).toBe('±0 kg')
    expect(litres(2150)).toBe('2.2 L')
  })

  it('says whether the weight follows the goal', () => {
    expect(onTrack('CUT', -0.4)).toBe(true)
    expect(onTrack('CUT', 0)).toBe(false)
    expect(onTrack('BULK', 0.15)).toBe(true)
    expect(onTrack('MAINTAIN', -0.3)).toBe(true)
    expect(onTrack('MAINTAIN', 0.8)).toBe(false)
  })

  it('caps a bar at its target', () => {
    expect(barPercent(2310, 2450)).toBe(94)
    expect(barPercent(2600, 2450)).toBe(100)
    expect(barPercent(100, 0)).toBe(0)
  })
})
