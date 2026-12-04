import { describe, expect, it } from 'vitest'
import { birthDateFor, bmr } from './bmr'

const ANA = { sex: 'FEMALE' as const, age: 30, heightCm: 168, weightKg: 64.9, bodyFatPercent: 24 }

describe('the BMR preview', () => {
  it('gives each formula’s basal rate, as the backend’s strategies do', () => {
    expect(Math.round(bmr('MIFFLIN_ST_JEOR', ANA))).toBe(1388)
    expect(Math.round(bmr('HARRIS_BENEDICT', ANA))).toBe(1438)
    expect(Math.round(bmr('KATCH_MCARDLE', ANA))).toBe(1435)
    expect(Math.round(bmr('MIFFLIN_ST_JEOR', { ...ANA, sex: 'MALE' }))).toBe(1554)
  })
})

describe('the birth date from an age', () => {
  it('goes back the age in years, keeping the day', () => {
    expect(birthDateFor(30, '2026-12-04')).toBe('1996-12-04')
  })

  it('turns 29 February into 28 February in a year without it', () => {
    expect(birthDateFor(1, '2028-02-29')).toBe('2027-02-28')
  })
})
