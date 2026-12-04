import { Link, useSearchParams } from 'react-router'
import { addDays, localToday, shortDay } from '../../shared/dates'
import { BackIcon } from '../../shared/ui/icons'
import { changePercent, signedKg, volume } from '../reports/reportMaths'
import type { Report, ReportPeriod } from '../reports/types'
import { useClientProgress, useCoachLinks } from './api'
import { SessionComments } from './SessionComments'
import { CoachLayout } from './CoachLayout'
import { useClientReport, useClientWeeks, useExportClientCsv } from './plansApi'

const CHART_WEEKS = 8

/**
 * A client's progress for their coach (ui-design canvas: CoachClientReport; FR-27, FR-28): the week or month in
 * numbers, eight weeks of volume, the days (or weeks) and the report's notes. The reports are the backend's Template
 * Method (`CoachClientReport` checks that the coach is the client's coach). Export is CSV; PDF is future work. The
 * coach comments on sessions in the Sessions card (FR-18); the design's plan adherence and records are not in the API.
 */
export function CoachReportPage() {
  const today = localToday()
  const [params, setParams] = useSearchParams()
  const links = useCoachLinks()
  const clients = (links.data ?? []).filter((link) => link.status === 'ACTIVE')
  const clientId = params.get('clientId') ?? clients[0]?.clientId ?? null
  const client = clients.find((link) => link.clientId === clientId)
  const period: ReportPeriod = params.get('period') === 'monthly' ? 'monthly' : 'weekly'
  const report = useClientReport(clientId, period, today)
  const before = useClientReport(report.data ? clientId : null, period, report.data ? addDays(report.data.from, -1) : today)
  const weeks = useClientWeeks(clientId, Array.from({ length: CHART_WEEKS }, (_, index) => addDays(today, -7 * (CHART_WEEKS - 1 - index))))
  const [progress] = useClientProgress(clientId ? [clientId] : [])
  const exportCsv = useExportClientCsv()
  const name = client ? client.clientEmail.split('@')[0] : ''
  const go = (next: { clientId?: string; period?: ReportPeriod }) =>
    setParams({ ...(next.clientId ?? clientId ? { clientId: (next.clientId ?? clientId)! } : {}),
      ...((next.period ?? period) === 'monthly' ? { period: 'monthly' } : {}) })

  return (
    <CoachLayout>
      {links.data && clients.length === 0 && (
        <section className="flex flex-col items-start gap-3 rounded-[28px] bg-surface p-6">
          <h1 className="font-display text-3xl font-bold">Reports</h1>
          <p className="text-sm text-muted">Reports appear once a client has accepted your invitation.</p>
          <Link to="/" className="text-sm font-semibold text-lime">Go to clients ›</Link>
        </section>
      )}
      {client && (
        <>
          <header className="flex flex-wrap items-center justify-between gap-4">
            <div className="flex items-center gap-4">
              <Link to="/" aria-label="Back to clients" className="flex size-11 items-center justify-center rounded-full bg-surface text-chalk">
                <BackIcon size={18} />
              </Link>
              <span aria-hidden="true" className="font-display flex size-14 items-center justify-center rounded-full bg-lime text-xl font-bold text-ground">
                {name.slice(0, 2).toUpperCase()}
              </span>
              <div className="flex flex-col gap-0.5">
                <h1 className="font-display text-[30px] font-bold tracking-[-0.02em]">{name}</h1>
                <span className="text-[13px] text-muted">
                  {client.clientEmail}{client.respondedAt && ` · client since ${shortDay(localToday(new Date(client.respondedAt)))}`}
                </span>
              </div>
            </div>
            <div className="flex flex-wrap gap-2">
              <div role="group" aria-label="Period" className="flex gap-1 rounded-full bg-surface p-1">
                {(['weekly', 'monthly'] as const).map((option) => (
                  <button key={option} type="button" aria-pressed={period === option} onClick={() => go({ period: option })}
                    className={`h-9 rounded-full px-3.5 text-[13px] ${period === option ? 'bg-chalk font-semibold text-ground' : 'text-muted'}`}>
                    {option === 'weekly' ? 'Weekly' : 'Monthly'}
                  </button>
                ))}
              </div>
              <button type="button" disabled={exportCsv.isPending} onClick={() => exportCsv.mutate({ clientId: client.clientId, period, date: today })}
                className="h-11 rounded-full bg-surface px-4 text-[13px] disabled:opacity-60">Export CSV</button>
              <button type="button" disabled aria-label="Export PDF, coming later"
                className="h-11 rounded-full bg-lime/30 px-4 text-[13px] font-semibold text-ground">PDF later</button>
            </div>
          </header>

          {clients.length > 1 && (
            <div role="group" aria-label="Clients" className="flex flex-wrap gap-1.5">
              {clients.map((link) => (
                <button key={link.clientId} type="button" aria-pressed={link.clientId === clientId} onClick={() => go({ clientId: link.clientId })}
                  className={`h-9 rounded-full px-4 text-[13px] ${link.clientId === clientId ? 'bg-chalk font-semibold text-ground' : 'bg-surface text-muted'}`}>
                  {link.clientEmail.split('@')[0]}
                </button>
              ))}
            </div>
          )}
          {exportCsv.error && <p role="alert" className="text-sm text-danger">{exportCsv.error.message}</p>}
          {report.isError && <p role="alert" className="text-danger">{report.error.message}</p>}
          {report.data && (
            <>
              <Numbers report={report.data} before={before.data} period={period} toReview={progress?.data?.suggestionsToReview ?? null} />
              <div className="flex flex-wrap items-start gap-5">
                <VolumeChart weeks={weeks.map((query) => query.data)} />
                <section aria-label={period === 'weekly' ? 'Days' : 'Weeks'}
                  className="flex min-w-0 flex-[2_1_340px] flex-col gap-3 rounded-[28px] bg-[#17181b] p-5">
                  <h2 className="text-lg font-semibold">{period === 'weekly' ? 'This week, day by day' : 'This month, week by week'}</h2>
                  <ul className="flex flex-col gap-1.5">
                    {report.data.rows.map((row) => (
                      <li key={row.from} className="flex gap-2 rounded-2xl bg-[#1e1f23] px-3.5 py-2.5 text-[13px]">
                        <b className="flex-1 font-medium">{period === 'weekly' ? row.label : `${shortDay(row.from)} – ${shortDay(row.to)}`}</b>
                        <span className="w-24 text-right text-muted">
                          {row.workouts > 0 ? `${row.workouts} × · ${volume(row.volumeKg)}` : 'rest'}
                        </span>
                        <span className="w-20 text-right text-muted">
                          {row.averageKcal !== null ? `${Math.round(row.averageKcal).toLocaleString('en-US')} kcal` : '–'}
                        </span>
                      </li>
                    ))}
                  </ul>
                  {report.data.notes.map((note) => (
                    <p key={note} className="rounded-2xl bg-ground px-3.5 py-2.5 text-[13px] leading-snug">{note}</p>
                  ))}
                </section>
              </div>
              <SessionComments clientId={client.clientId} name={name} sessions={progress?.data?.recentWorkouts ?? []} />
            </>
          )}
        </>
      )}
    </CoachLayout>
  )
}

function Numbers({ report, before, period, toReview }: { report: Report; before: Report | undefined; period: ReportPeriod;
  toReview: number | null }) {
  const { summary } = report
  const change = before ? changePercent(summary.volumeKg, before.summary.volumeKg) : null
  const last = period === 'weekly' ? 'week' : 'month'
  return (
    <section aria-label="Summary" className="grid grid-cols-[repeat(auto-fit,minmax(180px,1fr))] gap-3.5">
      <Tile label="Workouts" value={String(summary.workouts)} note={`${summary.trainingDays} of ${summary.days} days`} />
      <Tile label={period === 'weekly' ? 'Weekly volume' : 'Monthly volume'} value={volume(summary.volumeKg)}
        note={change !== null ? `${change > 0 ? '+' : change < 0 ? '−' : '±'}${Math.abs(change)}% vs last ${last}` : `nothing last ${last}`}
        good={change !== null && change > 0} />
      <Tile label="Avg calories" value={summary.averageKcal !== null ? Math.round(summary.averageKcal).toLocaleString('en-US') : '–'}
        note={`${summary.daysOnCalorieTarget} of ${summary.daysWithFood} logged days on target`} />
      <Tile label="Weight · 7d avg" value={summary.weightEndKg !== null ? `${summary.weightEndKg} kg` : '–'}
        note={summary.weightChangeKg !== null ? `${signedKg(summary.weightChangeKg)} this ${last}`
          : summary.weightEndKg !== null ? 'not enough weigh-ins for a trend' : 'no weigh-ins'}
        good={summary.weightChangeKg !== null} />
      <Link to="/" className="flex flex-col gap-1 rounded-3xl bg-lime p-[18px] text-ground">
        <span className="text-[13px] font-semibold">To review</span>
        <b className="font-display text-[32px]">{toReview ?? '…'}</b>
        <span className="text-xs font-medium">{toReview === 1 ? 'suggestion' : 'suggestions'} in your queue ›</span>
      </Link>
    </section>
  )
}

function Tile({ label, value, note, good }: { label: string; value: string; note: string; good?: boolean }) {
  return (
    <div className="flex flex-col gap-1 rounded-3xl bg-surface p-[18px]">
      <span className="text-[13px] text-muted">{label}</span>
      <b className="font-display text-[32px]">{value}</b>
      <span className={`text-xs ${good ? 'text-lime' : 'text-muted'}`}>{note}</span>
    </div>
  )
}

/** Eight weeks of volume, the current week in lime (the design's 12 weeks would be 12 reports; 8 keep it quick). */
function VolumeChart({ weeks }: { weeks: (Report | undefined)[] }) {
  const loaded = weeks.filter((week): week is Report => week !== undefined)
  const max = Math.max(...loaded.map((week) => week.summary.volumeKg)) || 1
  const description = loaded.length === weeks.length
    ? `Weekly volume over ${weeks.length} weeks: ${loaded.map((week) => volume(week.summary.volumeKg)).join(', ')}`
    : 'Weekly volume, loading'
  return (
    <section aria-label="Weekly volume" className="flex min-w-0 flex-[3_1_460px] flex-col gap-3.5 rounded-[28px] bg-[#17181b] p-5">
      <div className="flex items-center justify-between">
        <h2 className="text-lg font-semibold">Weekly volume · {weeks.length} weeks</h2>
        <span className="text-xs text-muted">tonnes</span>
      </div>
      <div role="img" aria-label={description} className="flex h-[220px] items-end gap-2.5 pt-2.5">
        {weeks.map((week, index) => {
          const now = index === weeks.length - 1
          const kg = week?.summary.volumeKg ?? 0
          return (
            <div key={week?.from ?? index} className="flex h-full flex-1 flex-col items-center justify-end gap-1.5">
              {now && week && <span className="text-xs font-semibold text-lime">{(kg / 1000).toFixed(1)}</span>}
              <span className={`w-full rounded-[10px] ${now ? 'bg-lime' : 'bg-line'}`}
                style={{ height: `${week ? Math.max(4, Math.round((kg / max) * 88)) : 4}%` }} />
              <span className={`text-[11px] ${now ? 'font-semibold text-chalk' : 'text-muted'}`}>
                {now ? 'Now' : week ? shortDay(week.from) : ''}
              </span>
            </div>
          )
        })}
      </div>
    </section>
  )
}
