import { dayOfMonth, weekday } from '../../shared/dates'
import type { WeekReport } from './types'

interface WeekStripProps {
  week: WeekReport
  today: string
  /** The day Today shows; pressing another day shows that one. */
  selected: string
  onSelect: (day: string) => void
  /** The plan's days this week; without a plan the strip only counts. */
  goal: number | null
}

/**
 * "Weekly goal" (ui-design canvas: Dashboard): Monday to Sunday, from the weekly report (FR-27). A day with a workout
 * has a lime dot, the day shown is the light pill and today has a light ring. Pressing a past day shows that day;
 * the days still to come cannot be pressed.
 */
export function WeekStrip({ week, today, selected, onSelect, goal }: WeekStripProps) {
  const done = week.summary.workouts
  const unit = (goal ?? done) === 1 ? 'workout' : 'workouts'
  return (
    <section aria-labelledby="week-title" className="flex flex-col gap-2.5">
      <div className="flex items-baseline justify-between">
        <h2 id="week-title" className="text-base font-semibold">
          {goal ? 'Weekly goal' : 'This week'}
        </h2>
        <span className="text-[13px] text-muted">
          {goal ? `${done} / ${goal} ${unit}` : `${done} ${unit}`}
        </span>
      </div>
      <ol className="grid grid-cols-7 gap-1.5">
        {week.rows.map((row) => {
          const isToday = row.from === today
          const isSelected = row.from === selected
          const trained = row.workouts > 0
          return (
            <li key={row.from} aria-current={isToday ? 'date' : undefined}>
              <button
                type="button"
                aria-pressed={isSelected}
                disabled={row.from > today}
                onClick={() => onSelect(row.from)}
                className={`flex h-[58px] w-full flex-col items-center justify-center gap-1 rounded-full text-[11px] disabled:opacity-50 ${
                  isSelected ? 'bg-chalk font-semibold text-ground' : 'bg-surface text-muted'
                } ${isToday && !isSelected ? 'ring-1 ring-chalk' : ''}`}
              >
                {weekday(row.from)}
                {trained && !isSelected ? (
                  <span className="size-2 rounded-full bg-lime" />
                ) : (
                  <span className={`text-[13px] ${isSelected ? '' : 'text-chalk'}`}>{dayOfMonth(row.from)}</span>
                )}
                <span className="sr-only">{trained ? `, ${row.workouts} ${row.workouts === 1 ? 'workout' : 'workouts'}` : ', rest'}</span>
              </button>
            </li>
          )
        })}
      </ol>
    </section>
  )
}
