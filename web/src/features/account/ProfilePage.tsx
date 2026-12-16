import { Link } from 'react-router'
import { ClientLayout } from '../../app/ClientLayout'
import { useAuth } from '../../shared/auth/AuthContext'
import { addDays, localToday, shortDay } from '../../shared/dates'
import { EndCoachingButton } from '../coach/EndCoachingButton'
import { useMyCoaches } from '../today/api'
import { useExportCsv, useProfile, useReport } from './api'
import { AccountActions } from './AccountActions'
import { NotificationSwitches } from './NotificationSwitches'
import type { ActivityLevel, Goal, ReportSummary } from './types'

const GOAL_LABELS: Record<Goal, string> = { CUT: 'Cut', BULK: 'Bulk', MAINTAIN: 'Maintain' }
const ACTIVITY_LABELS: Record<ActivityLevel, string> = {
  SEDENTARY: 'Sedentary', LIGHT: 'Light', MODERATE: 'Moderate', ACTIVE: 'Active', VERY_ACTIVE: 'Very active',
}

/**
 * Profile (ui-design canvas: Profile; FR-03, FR-27, FR-28): who the client is, their coach (FR-17), their reports with CSV export, the
 * notification channels (FR-25), privacy, and the GDPR account actions (FR-30). PDF export (FR-28) is future work
 * and is shown as such.
 */
export function ProfilePage() {
  const { session, signOut } = useAuth()
  const today = localToday()
  const profile = useProfile()
  const coaches = useMyCoaches()
  const name = (session?.email ?? '').split('@')[0]
  const coach = coaches.data?.find((link) => link.status === 'ACTIVE')
  const lastWeek = addDays(today, -7)

  return (
    <ClientLayout>
      <header className="flex items-center gap-3.5">
        <span aria-hidden="true"
          className="font-display flex size-16 items-center justify-center rounded-full bg-lime text-[22px] font-bold text-ground">
          {name.slice(0, 2).toUpperCase()}
        </span>
        <div className="flex min-w-0 flex-1 flex-col gap-0.5">
          <h1 className="font-display truncate text-[22px] font-bold">{name}</h1>
          <span className="text-[13px] text-muted">
            Client{coach ? ` · coached by ${coach.coachEmail.split('@')[0]}` : ''}
          </span>
        </div>
        <Link to="/onboarding" className="inline-flex h-9 items-center rounded-full bg-surface px-3.5 text-[13px]">Edit</Link>
      </header>

      {profile.data === null && (
        <Link to="/onboarding" className="rounded-3xl border border-dashed border-lime/50 p-4 text-sm text-olive-text">
          Finish your profile to get your calorie target and the right progression for your goal ›
        </Link>
      )}
      {profile.data && (
        <section aria-label="About you" className="grid grid-cols-4 gap-1.5">
          <Fact value={String(profile.data.age)} unit="years" />
          <Fact value={String(profile.data.heightCm)} unit="cm" />
          <Fact value={ACTIVITY_LABELS[profile.data.activityLevel]} unit="activity" />
          <Fact value={GOAL_LABELS[profile.data.goal]} unit="goal" highlight />
        </section>
      )}

      {coach && (
        <section aria-labelledby="coach-title" className="flex items-center gap-3 rounded-3xl bg-surface p-3.5">
          <div className="flex min-w-0 flex-1 flex-col gap-0.5">
            <h2 id="coach-title" className="text-[15px] font-semibold">Your coach</h2>
            <span className="truncate text-xs text-muted">{coach.coachEmail}</span>
          </div>
          <EndCoachingButton linkId={coach.id} name={coach.coachEmail.split('@')[0]}
            consequence="They no longer see your progress or review your suggestions. You keep your current plan." />
        </section>
      )}

      <section aria-labelledby="reports-title" className="flex flex-col gap-2.5 rounded-3xl bg-surface p-3.5">
        <div className="flex items-center justify-between">
          <h2 id="reports-title" className="text-[15px] font-semibold">Reports</h2>
          <span className="text-xs text-muted">Week and month so far</span>
        </div>
        <ReportRow period="weekly" date={today} />
        <div className="h-px bg-line" />
        <ReportRow period="weekly" date={lastWeek} />
        <div className="h-px bg-line" />
        <ReportRow period="monthly" date={today} />
        <span className="text-xs text-muted">PDF export comes in a later version.</span>
      </section>

      <NotificationSwitches />

      <div className="flex flex-col gap-1.5">
        <Link to="/me/privacy" className="flex h-12 items-center justify-between rounded-full bg-surface px-4 text-sm">
          Privacy &amp; visibility<span aria-hidden="true" className="text-muted">›</span>
        </Link>
        <AccountActions />
        <button type="button" onClick={signOut} className="mt-1 h-12 rounded-full border border-line text-sm">Sign out</button>
      </div>
    </ClientLayout>
  )
}

function Fact({ value, unit, highlight }: { value: string; unit: string; highlight?: boolean }) {
  return (
    <span className={`flex flex-col items-center gap-0.5 rounded-[18px] py-2.5 ${highlight ? 'bg-lime/14' : 'bg-surface'}`}>
      <b className={`text-[15px] ${highlight ? 'text-lime' : ''}`}>{value}</b>
      <span className="text-[11px] text-muted">{unit}</span>
    </span>
  )
}

/** One report: its period, a one-line summary, CSV (FR-28) and the PDF placeholder. */
function ReportRow({ period, date }: { period: 'weekly' | 'monthly'; date: string }) {
  const report = useReport(period, date)
  const exportCsv = useExportCsv()
  const label = report.data ? reportLabel(period, report.data) : period === 'weekly' ? 'Weekly' : 'Monthly'
  return (
    <div className="flex flex-col gap-1">
      <div className="flex items-center gap-2.5">
        <Link to={`/me/reports?${new URLSearchParams({ ...(period === 'monthly' ? { period } : {}), date })}`}
          aria-label={`Open ${label}`} className="flex min-w-0 flex-1 flex-col text-chalk">
          <span className="text-sm">{label} <span aria-hidden="true" className="text-muted">›</span></span>
          <span className="text-xs text-muted">{report.data ? summaryLine(report.data) : 'Loading…'}</span>
        </Link>
        <button type="button" aria-label={`Download ${label} as CSV`} disabled={exportCsv.isPending}
          onClick={() => exportCsv.mutate({ period, date })}
          className="inline-flex h-8 items-center rounded-full bg-line px-2.5 text-xs disabled:opacity-60">CSV</button>
        <button type="button" aria-label={`${label} as PDF, coming later`} disabled
          className="inline-flex h-8 items-center rounded-full bg-chalk/30 px-2.5 text-xs font-semibold text-ground">PDF</button>
      </div>
      {exportCsv.error && <p role="alert" className="text-xs text-danger">{exportCsv.error.message}</p>}
    </div>
  )
}

function reportLabel(period: 'weekly' | 'monthly', report: ReportSummary): string {
  if (period === 'monthly') {
    const [year, month] = report.from.split('-').map(Number)
    return `Monthly · ${new Date(year, month - 1, 1).toLocaleDateString('en-GB', { month: 'long' })}`
  }
  return `Weekly · ${shortDay(report.from)} – ${shortDay(report.to)}`
}

/** "4 workouts · 1,650 kcal avg · −0.4 kg", leaving out what the period has no data for. */
function summaryLine(report: ReportSummary): string {
  const kcal = report.rows.map((row) => row.averageKcal).filter((value): value is number => value !== null)
  const parts = [`${report.summary.workouts} ${report.summary.workouts === 1 ? 'workout' : 'workouts'}`]
  if (kcal.length > 0) {
    parts.push(`${Math.round(kcal.reduce((sum, value) => sum + value, 0) / kcal.length).toLocaleString('en-US')} kcal avg`)
  }
  const change = report.summary.weightChangeKg
  if (change !== null) {
    parts.push(`${change > 0 ? '+' : change < 0 ? '−' : '±'}${Math.abs(change).toFixed(1)} kg`)
  }
  return parts.join(' · ')
}
