import type { ReactNode } from 'react'
import { Link, useSearchParams } from 'react-router'
import { ClientLayout } from '../../app/ClientLayout'
import { addDays, localToday, shortDay } from '../../shared/dates'
import { BackIcon } from '../../shared/ui/icons'
import { useExportCsv } from '../account/api'
import { useFullReport, useReportTarget } from './api'
import { barPercent, changePercent, litres, onTrack, signedKg, volume } from './reportMaths'
import type { Report, ReportPeriod, ReportTarget } from './types'

const GOAL_WORDS = { CUT: 'cut', BULK: 'bulk', MAINTAIN: 'maintenance' } as const

/**
 * The weekly or monthly report (ui-design canvas: WeeklyReport; FR-27, FR-28): training with a bar per day (or per
 * week of a month) and the change against the period before, average calories and water against the target, the
 * weight's 7-day average, the rows, and the report's notes. The report is the backend's Template Method; the period
 * before is a second report. Export is CSV; PDF is future work. The design's protein average, planned workouts and
 * records are not in the report, so its notes and days on target take their places.
 */
export function ReportPage() {
  const today = localToday()
  const [params, setParams] = useSearchParams()
  const period: ReportPeriod = params.get('period') === 'monthly' ? 'monthly' : 'weekly'
  const date = params.get('date') && params.get('date')! <= today ? params.get('date')! : today
  const report = useFullReport(period, date)
  const before = useFullReport(period, report.data ? addDays(report.data.from, -1) : date)
  const target = useReportTarget()
  const exportCsv = useExportCsv()
  const go = (next: { period?: ReportPeriod; date?: string }) => {
    const nextPeriod = next.period ?? period
    const nextDate = next.date ?? date
    setParams({ ...(nextPeriod === 'monthly' ? { period: 'monthly' } : {}), ...(nextDate === today ? {} : { date: nextDate }) })
  }

  return (
    <ClientLayout nav={false}>
      <header className="flex items-center gap-3">
        <Link to="/me" aria-label="Back to profile" className="flex size-11 items-center justify-center rounded-full bg-surface text-chalk">
          <BackIcon size={18} />
        </Link>
        <div className="flex min-w-0 flex-1 flex-col">
          <span className="text-xs text-muted">{period === 'weekly' ? 'Weekly report' : 'Monthly report'}</span>
          <h1 className="font-display truncate text-[22px] font-bold">{report.data ? heading(period, report.data) : '…'}</h1>
        </div>
        <div role="group" aria-label="Period" className="flex gap-1 rounded-full bg-surface p-1">
          {(['weekly', 'monthly'] as const).map((option) => (
            <button key={option} type="button" aria-pressed={period === option} onClick={() => go({ period: option })}
              className={`h-8 rounded-full px-3 text-xs ${period === option ? 'bg-chalk font-semibold text-ground' : 'text-muted'}`}>
              {option === 'weekly' ? 'Week' : 'Month'}
            </button>
          ))}
        </div>
      </header>

      {report.data && (
        <div className="flex items-center justify-between text-[13px]">
          <button type="button" onClick={() => go({ date: addDays(report.data.from, -1) })} className="h-9 rounded-full bg-surface px-3.5 text-muted">
            ‹ {period === 'weekly' ? 'Previous week' : 'Previous month'}
          </button>
          <button type="button" disabled={report.data.to >= today} onClick={() => go({ date: addDays(report.data.to, 1) })}
            className="h-9 rounded-full bg-surface px-3.5 text-muted disabled:opacity-30">
            {period === 'weekly' ? 'Next week' : 'Next month'} ›
          </button>
        </div>
      )}

      {report.isPending && <p className="text-muted">Loading…</p>}
      {report.isError && <p role="alert" className="text-danger">{report.error.message}</p>}
      {report.data && (
        <>
          <Training report={report.data} before={before.data} period={period} />
          <div className="grid grid-cols-2 gap-2">
            <Calories report={report.data} target={target.data ?? null} />
            <Tile label="Days on target">
              <b className="font-display text-[22px]">{report.data.summary.daysOnCalorieTarget} / {report.data.summary.daysWithFood}</b>
              <span className="text-[11px] text-muted">days with food logged</span>
            </Tile>
            <Weight report={report.data} goal={target.data?.goal ?? null} />
            <Tile label="Water">
              <b className="font-display text-[22px]">{report.data.summary.averageWaterMl !== null ? litres(report.data.summary.averageWaterMl) : '–'}</b>
              <span className="text-[11px] text-muted">
                avg / day{target.data ? ` · target ${litres(target.data.waterMl)}` : ''}
              </span>
            </Tile>
          </div>

          <section aria-label={period === 'weekly' ? 'Days' : 'Weeks'} className="flex flex-col gap-1.5">
            <span className="text-xs tracking-[0.08em] text-muted uppercase">{period === 'weekly' ? 'Days' : 'Weeks'}</span>
            <ul className="flex flex-col gap-1 rounded-[20px] bg-[#17181b] px-3.5 py-2">
              {report.data.rows.map((row) => (
                <li key={row.from} className="flex gap-2 py-1 text-[13px]">
                  <span className="flex-1">{period === 'weekly' ? row.label : `${shortDay(row.from)} – ${shortDay(row.to)}`}</span>
                  <span className="w-20 text-right text-muted">{row.workouts > 0 ? volume(row.volumeKg) : 'rest'}</span>
                  <span className="w-20 text-right text-muted">{row.averageKcal !== null ? `${Math.round(row.averageKcal).toLocaleString('en-US')} kcal` : '–'}</span>
                </li>
              ))}
            </ul>
          </section>

          {report.data.notes.length > 0 && (
            <section aria-label="Notes" className="flex flex-col gap-2">
              <span className="text-xs tracking-[0.08em] text-muted uppercase">Notes</span>
              {report.data.notes.map((note) => (
                <p key={note} className="flex items-start gap-3 rounded-[20px] bg-[#17181b] px-3.5 py-2.5 text-sm">
                  <span aria-hidden="true" className="mt-1.5 size-2 shrink-0 rounded-full bg-lime" />{note}
                </p>
              ))}
            </section>
          )}

          {exportCsv.error && <p role="alert" className="text-sm text-danger">{exportCsv.error.message}</p>}
          <div className="mt-auto flex gap-2.5">
            <button type="button" disabled={exportCsv.isPending} onClick={() => exportCsv.mutate({ period, date })}
              className="h-[54px] flex-1 rounded-full border-[1.5px] border-[#3a3b40] text-[15px] font-semibold disabled:opacity-60">
              Export CSV
            </button>
            <button type="button" disabled aria-label="Export PDF, coming later"
              className="h-[54px] flex-1 rounded-full bg-chalk/30 text-[15px] font-bold text-ground">
              PDF later
            </button>
          </div>
        </>
      )}
    </ClientLayout>
  )
}

/** "30 Nov – 6 Dec" for a week, "December 2026" for a month. */
function heading(period: ReportPeriod, report: Report): string {
  if (period === 'monthly') {
    const [year, month] = report.from.split('-').map(Number)
    return new Date(year, month - 1, 1).toLocaleDateString('en-GB', { month: 'long', year: 'numeric' })
  }
  return `${dayMonth(report.from)} – ${dayMonth(report.to)}`
}

/** "2026-11-30" → "30 Nov": short enough for the title on a phone. */
function dayMonth(day: string): string {
  const [year, month, date] = day.split('-').map(Number)
  return new Date(year, month - 1, date).toLocaleDateString('en-GB', { day: 'numeric', month: 'short' })
}

function Training({ report, before, period }: { report: Report; before: Report | undefined; period: ReportPeriod }) {
  const change = before ? changePercent(report.summary.volumeKg, before.summary.volumeKg) : null
  const max = Math.max(...report.rows.map((row) => row.volumeKg)) || 1
  const trained = report.rows.filter((row) => row.workouts > 0).map((row) => row.label)
  return (
    <section aria-label="Training" className="flex flex-col gap-3 rounded-[28px] bg-lime p-[18px] text-ground">
      <div className="flex justify-between text-xs font-semibold">
        <span>Training</span>
        <span>
          {report.summary.workouts} {report.summary.workouts === 1 ? 'workout' : 'workouts'} · {report.summary.trainingDays} of {report.summary.days} days
        </span>
      </div>
      <div className="flex items-end justify-between gap-3">
        <div className="flex flex-col">
          <b className="font-display text-[44px] leading-[0.95] font-extrabold">{volume(report.summary.volumeKg)}</b>
          <span className="text-[13px] font-medium">
            volume{change !== null && ` · ${change > 0 ? '+' : change < 0 ? '−' : '±'}${Math.abs(change)}% vs last ${period === 'weekly' ? 'week' : 'month'}`}
          </span>
        </div>
        <div role="img" className="flex h-14 items-end gap-[5px]"
          aria-label={trained.length > 0 ? `Training on ${trained.join(', ')}` : 'No training'}>
          {report.rows.map((row) => (
            <span key={row.from} className={`w-3 rounded ${row.workouts > 0 ? 'bg-ground' : 'bg-ground/25'}`}
              style={{ height: `${row.workouts > 0 ? Math.max(20, Math.round((row.volumeKg / max) * 100)) : 10}%` }} />
          ))}
        </div>
      </div>
    </section>
  )
}

function Calories({ report, target }: { report: Report; target: ReportTarget | null }) {
  const average = report.summary.averageKcal
  return (
    <Tile label="Avg calories">
      <b className="font-display text-[22px]">{average !== null ? Math.round(average).toLocaleString('en-US') : '–'}</b>
      {target && average !== null && (
        <>
          <span className="block h-[5px] rounded-[3px] bg-line">
            <span className="block h-[5px] rounded-[3px] bg-lime" style={{ width: `${barPercent(average, target.kcal)}%` }} />
          </span>
          <span className="text-[11px] text-muted">
            {Math.round((average / target.kcal) * 100)}% of {target.kcal.toLocaleString('en-US')} target
          </span>
        </>
      )}
      {average === null && <span className="text-[11px] text-muted">no food logged</span>}
    </Tile>
  )
}

function Weight({ report, goal }: { report: Report; goal: ReportTarget['goal'] | null }) {
  const { weightEndKg, weightChangeKg } = report.summary
  return (
    <Tile label="Weight · 7-day avg">
      <b className="font-display text-[22px]">{weightEndKg !== null ? `${weightEndKg} kg` : '–'}</b>
      {weightChangeKg !== null && (
        <span className={`text-[11px] ${goal && onTrack(goal, weightChangeKg) ? 'text-lime' : 'text-muted'}`}>
          {signedKg(weightChangeKg)}
          {goal && (onTrack(goal, weightChangeKg) ? ` · on track for ${GOAL_WORDS[goal]}` : ` · goal: ${GOAL_WORDS[goal]}`)}
        </span>
      )}
      {weightEndKg === null && <span className="text-[11px] text-muted">no weigh-ins</span>}
    </Tile>
  )
}

function Tile({ label, children }: { label: string; children: ReactNode }) {
  return (
    <section aria-label={label} className="flex flex-col gap-1.5 rounded-[22px] bg-surface p-3.5">
      <span className="text-xs text-muted">{label}</span>
      {children}
    </section>
  )
}
