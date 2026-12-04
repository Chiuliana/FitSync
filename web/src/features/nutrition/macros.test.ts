import { describe, expect, it } from 'vitest'
import { add, macroLine, portion, stepGrams } from './macros'

const SALMON = { kcal: 208, proteinG: 20, carbsG: 0, fatG: 13 }

describe('the macro maths', () => {
  it('scales per 100 g to the portion', () => {
    expect(portion(SALMON, 150)).toEqual({ kcal: 312, proteinG: 30, carbsG: 0, fatG: 19.5 })
  })

  it('adds portions up and writes them short', () => {
    expect(add(portion(SALMON, 150), { kcal: 130, proteinG: 2.7, carbsG: 28.2, fatG: 0.3 }))
      .toEqual({ kcal: 442, proteinG: 32.7, carbsG: 28.2, fatG: 19.8 })
    expect(macroLine(SALMON)).toBe('208 kcal · P 20 · C 0 · F 13')
  })

  it('moves the grams by 10 between 10 and 1000', () => {
    expect(stepGrams(150, 1)).toBe(160)
    expect(stepGrams(10, -1)).toBe(10)
    expect(stepGrams(1000, 1)).toBe(1000)
  })
})
