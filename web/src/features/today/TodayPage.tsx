import { ClientLayout } from '../../app/ClientLayout'
import { localToday } from '../../shared/dates'
import { useDailyTarget, useDashboard, useMyPlan, useWeek } from './api'
import { CaloriesCard } from './CaloriesCard'
import { CoachInvitationCard } from './CoachInvitationCard'
import { nextPlanDay } from './planDay'
import { PlanCard } from './PlanCard'
import { SetupCard } from './SetupCard'
import { TodayHeader } from './TodayHeader'
import { WaterCard } from './WaterCard'
import { WeekStrip } from './WeekStrip'
import { WeightCard } from './WeightCard'

/**
 * Today (ui-design canvas: Dashboard; FR-26): the client's day on one screen. The day's numbers come from one call
 * to the backend's dashboard Facade; the week, the plan and the macro targets from their own endpoints. The day is
 * the client's own (their time zone), not the server's. The workout card works even when the day cannot be read.
 */
export function TodayPage() {
  const today = localToday()
  const dashboard = useDashboard(today)
  const week = useWeek(today)
  const plan = useMyPlan()
  const target = useDailyTarget()
  const doneThisWeek = week.data?.summary.workouts ?? 0
  const next = plan.data ? nextPlanDay(plan.data, today, doneThisWeek) : null

  return (
    <ClientLayout>
      <TodayHeader />
      <SetupCard />
      <CoachInvitationCard />
      {week.data && <WeekStrip week={week.data} today={today} goal={next?.daysPerWeek ?? null} />}
      <PlanCard next={next} doneThisWeek={doneThisWeek} training={dashboard.data?.training} />
      {dashboard.isPending && <p className="text-muted">Loading your day…</p>}
      {dashboard.isError && (
        <p role="alert" className="text-danger">
          {dashboard.error.message}
        </p>
      )}
      {dashboard.data && (
        <div className="grid grid-cols-2 gap-2.5">
          <CaloriesCard nutrition={dashboard.data.nutrition} target={target.data ?? null} />
          <WaterCard nutrition={dashboard.data.nutrition} />
          <WeightCard weight={dashboard.data.weight} today={today} />
        </div>
      )}
    </ClientLayout>
  )
}
