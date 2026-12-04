import type { Formula, Sex } from './types'

export interface Body {
  sex: Sex
  age: number
  heightCm: number
  weightKg: number
  /** Only Katch–McArdle uses it. */
  bodyFatPercent: number
}

/**
 * The basal metabolic rate each formula gives, shown next to the formulas so the client can compare them before
 * choosing (ui-design canvas: ProfileSetup). It is a preview: the backend computes the real target (FR-12, the
 * Strategy pattern), from the 7-day average weight.
 */
export function bmr(formula: Formula, body: Body): number {
  const male = body.sex === 'MALE'
  switch (formula) {
    case 'MIFFLIN_ST_JEOR':
      return 10 * body.weightKg + 6.25 * body.heightCm - 5 * body.age + (male ? 5 : -161)
    case 'HARRIS_BENEDICT':
      return male
        ? 88.362 + 13.397 * body.weightKg + 4.799 * body.heightCm - 5.677 * body.age
        : 447.593 + 9.247 * body.weightKg + 3.098 * body.heightCm - 4.33 * body.age
    case 'KATCH_MCARDLE':
      return 370 + 21.6 * body.weightKg * (1 - body.bodyFatPercent / 100)
  }
}

/** The birth date of someone who is `age` today: the same day and month, `age` years back (29 Feb → 28 Feb). */
export function birthDateFor(age: number, today: string): string {
  const [year, month, day] = today.split('-').map(Number)
  const birthYear = year - age
  const lastDay = new Date(birthYear, month, 0).getDate()
  return `${birthYear}-${String(month).padStart(2, '0')}-${String(Math.min(day, lastDay)).padStart(2, '0')}`
}
