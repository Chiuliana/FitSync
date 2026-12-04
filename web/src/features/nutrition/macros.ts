import type { Macros } from './types'

/** The macros of `grams` of something with `per100g`, to one decimal (kcal whole), as the backend rounds them. */
export function portion(per100g: Macros, grams: number): Macros {
  const share = grams / 100
  return {
    kcal: Math.round(per100g.kcal * share),
    proteinG: oneDecimal(per100g.proteinG * share),
    carbsG: oneDecimal(per100g.carbsG * share),
    fatG: oneDecimal(per100g.fatG * share),
  }
}

export function add(...all: Macros[]): Macros {
  return all.reduce((sum, macros) => ({
    kcal: sum.kcal + macros.kcal,
    proteinG: oneDecimal(sum.proteinG + macros.proteinG),
    carbsG: oneDecimal(sum.carbsG + macros.carbsG),
    fatG: oneDecimal(sum.fatG + macros.fatG),
  }), { kcal: 0, proteinG: 0, carbsG: 0, fatG: 0 })
}

/** "208 kcal · P 20 · C 0 · F 13" */
export function macroLine(macros: Macros): string {
  return `${Math.round(macros.kcal)} kcal · P ${trim(macros.proteinG)} · C ${trim(macros.carbsG)} · F ${trim(macros.fatG)}`
}

/** 19.50 → "19.5", 30.0 → "30" */
export function trim(value: number): string {
  return String(oneDecimal(value))
}

function oneDecimal(value: number): number {
  return Math.round(value * 10) / 10
}

/** One step of the grams stepper: 10 g, never below 10 or above the backend's 1000 g. */
export function stepGrams(grams: number, direction: 1 | -1): number {
  return Math.min(1000, Math.max(10, grams + direction * 10))
}
