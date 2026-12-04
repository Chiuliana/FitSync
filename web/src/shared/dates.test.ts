import { describe, expect, it } from 'vitest'
import { addDays, dayOfMonth, daysAgo, daysBetween, greeting, localToday, longDay, shortDay, weekday } from './dates'

describe('days', () => {
  it('reads today in the user’s own time zone', () => {
    expect(localToday(new Date(2026, 11, 28, 0, 30))).toBe('2026-12-28')
  })

  it('moves across months and years', () => {
    expect(addDays('2026-12-28', 5)).toBe('2027-01-02')
    expect(addDays('2027-03-01', -1)).toBe('2027-02-28')
    expect(addDays('2026-12-28', -29)).toBe('2026-11-29')
  })

  it('names a day briefly', () => {
    expect(shortDay('2026-12-28')).toBe('Mon 28 Dec')
  })

  it('counts the days between two days, across a year', () => {
    expect(daysBetween('2026-12-28', '2027-01-04')).toBe(7)
    expect(daysBetween('2026-12-28', '2026-12-28')).toBe(0)
    expect(daysBetween('2026-12-28', '2026-12-27')).toBe(-1)
  })

  it('names the weekday and the day of the month', () => {
    expect(weekday('2026-12-28')).toBe('Mon')
    expect(dayOfMonth('2026-12-09')).toBe(9)
  })

  it('greets by the time of day', () => {
    expect(greeting(new Date(2026, 11, 28, 8))).toBe('Good morning')
    expect(greeting(new Date(2026, 11, 28, 12))).toBe('Good afternoon')
    expect(greeting(new Date(2026, 11, 28, 18))).toBe('Good evening')
  })

  it('names a day in full', () => {
    expect(longDay('2026-12-30')).toBe('Wednesday, 30 December')
  })

  it('says how long ago something happened', () => {
    expect(daysAgo(new Date(2026, 11, 30, 9).toISOString(), '2026-12-30')).toBe('Today')
    expect(daysAgo(new Date(2026, 11, 29, 23).toISOString(), '2026-12-30')).toBe('Yesterday')
    expect(daysAgo(new Date(2026, 11, 25, 8).toISOString(), '2026-12-30')).toBe('5 days ago')
  })
})
