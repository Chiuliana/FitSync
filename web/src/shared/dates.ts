/**
 * Days as the backend speaks them: ISO dates such as "2026-12-28", in the user's own time zone. A day is the user's
 * day, not the server's: a weigh-in at 00:30 in Bucharest belongs to the new day even if the server still says
 * yesterday in UTC.
 */

/** Today in the user's time zone, e.g. "2026-12-28". */
export function localToday(now: Date = new Date()): string {
  return isoDay(now)
}

/** The ISO day `days` before (negative) or after `day`. */
export function addDays(day: string, days: number): string {
  const [year, month, date] = day.split('-').map(Number)
  return isoDay(new Date(year, month - 1, date + days))
}

/** "2026-12-28" → "Mon 28 Dec". */
export function shortDay(day: string): string {
  const [year, month, date] = day.split('-').map(Number)
  return new Date(year, month - 1, date).toLocaleDateString('en-GB', {
    weekday: 'short',
    day: 'numeric',
    month: 'short',
  }).replace(',', '')
}

/** Whole days from `from` to `to`: 1 when `to` is the next day, negative when `to` comes first. */
export function daysBetween(from: string, to: string): number {
  const [fy, fm, fd] = from.split('-').map(Number)
  const [ty, tm, td] = to.split('-').map(Number)
  return Math.round((Date.UTC(ty, tm - 1, td) - Date.UTC(fy, fm - 1, fd)) / 86_400_000)
}

/** "2026-12-28" → "Mon". */
export function weekday(day: string): string {
  return shortDay(day).split(' ')[0]
}

/** "2026-12-28" → 28. */
export function dayOfMonth(day: string): number {
  return Number(day.split('-')[2])
}

/** "Good morning" before noon, "Good afternoon" until 18:00, then "Good evening". */
export function greeting(now: Date = new Date()): string {
  const hour = now.getHours()
  return hour < 12 ? 'Good morning' : hour < 18 ? 'Good afternoon' : 'Good evening'
}

/** "2026-12-28" → "Monday, 28 December". */
export function longDay(day: string): string {
  const [year, month, date] = day.split('-').map(Number)
  const value = new Date(year, month - 1, date)
  // Built from parts: whether the whole format has a comma differs between browsers and Node.
  const part = (options: Intl.DateTimeFormatOptions) => value.toLocaleDateString('en-GB', options)
  return `${part({ weekday: 'long' })}, ${date} ${part({ month: 'long' })}`
}

/** When something happened, said simply: "Today", "Yesterday", "3 days ago" (an instant, seen from `today`). */
export function daysAgo(instant: string, today: string): string {
  const days = daysBetween(localToday(new Date(instant)), today)
  return days <= 0 ? 'Today' : days === 1 ? 'Yesterday' : `${days} days ago`
}

function isoDay(date: Date): string {
  const pad = (value: number) => String(value).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}
