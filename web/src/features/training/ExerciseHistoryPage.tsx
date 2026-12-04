import { useState } from 'react'
import { Link, useParams } from 'react-router'
import { ClientLayout } from '../../app/ClientLayout'
import { localToday, shortDay } from '../../shared/dates'
import { BackIcon } from '../../shared/ui/icons'
import { useProfile } from '../account/api'
import { useExerciseHistory, useExercises } from './api'
import { chartPoints } from './historyChart'
import { describeSets, estimatedOneRepMax, exerciseMeta, formatNumber, rpeRange, STRATEGY_LABELS, strategyFor, topSet, volumeKg,
  type Strategy } from './labels'
import { formatKg } from './prefill'

const CHART_WIDTH = 326
const CHART_HEIGHT = 140
/** The last twelve sessions fit the chart's width on a phone. */
const SESSIONS_SHOWN = 12

type Measure = 'e1rm' | 'top' | 'volume'
const LABELS: Record<Measure, string> = { e1rm: 'Est. 1RM', top: 'Top set', volume: 'Volume' }

/**
 * Exercise history and records (ui-design canvas: ExerciseHistory; FR-08, FR-09): the three records (maximum weight,
 * estimated 1RM, best volume), a chart of the estimated 1RM, the top set or the volume of each session with the
 * record marked, the progression strategy the engine uses for this exercise, and every session.
 */
export function ExerciseHistoryPage() {
  const { exerciseId = '' } = useParams()
  const exercises = useExercises()
  const exercise = exercises.data?.find((item) => item.id === exerciseId)
  const history = useExerciseHistory(exerciseId)
  const profile = useProfile()
  const [measure, setMeasure] = useState<Measure>('e1rm')
  const sessions = history.data?.workouts ?? []
  const record = history.data?.maxWeight ?? null
  const oneRepMax = history.data?.estimatedOneRepMax ?? null
  const bestVolume = history.data?.bestVolume ?? null
  const recordFor = { e1rm: oneRepMax, top: record, volume: bestVolume }
  const strategy = exercise ? strategyFor(exercise, profile.data?.goal) : null

  return (
    <ClientLayout>
      <header className="flex items-center gap-3">
        <Link to={`/exercises/${exerciseId}`} aria-label="Back to the exercise"
          className="flex size-11 items-center justify-center rounded-full bg-surface text-chalk">
          <BackIcon size={18} />
        </Link>
        <div className="flex min-w-0 flex-1 flex-col">
          <span className="text-xs text-muted">{exercise ? exerciseMeta(exercise, true) : ''}</span>
          <h1 className="font-display truncate text-2xl font-bold">{exercise?.name ?? 'Exercise'}</h1>
        </div>
      </header>

      {history.isPending && <p className="text-muted">Loading…</p>}
      {history.isError && <p role="alert" className="text-danger">{history.error.message}</p>}
      {history.data && sessions.length === 0 && (
        <p className="rounded-3xl bg-surface p-4 text-sm text-muted">No completed workout with this exercise yet.</p>
      )}

      {sessions.length > 0 && (
        <>
          <section aria-label="Records" className="grid grid-cols-3 gap-2">
            <Stat label="Max weight" value={record ? formatKg(record.weightKg) : '—'}
              note={record ? shortDay(localToday(new Date(record.achievedAt))) : ''} highlight />
            <Stat label="Est. 1RM" value={oneRepMax ? formatKg(oneRepMax.weightKg) : '—'}
              note={oneRepMax ? shortDay(localToday(new Date(oneRepMax.achievedAt))) : 'sets of up to 12 reps'} />
            <Stat label="Best volume" value={bestVolume ? `${formatNumber(Math.round(bestVolume.weightKg))} kg` : '—'}
              note={bestVolume ? shortDay(localToday(new Date(bestVolume.achievedAt))) : ''} />
          </section>

          <HistoryChart measure={measure} onMeasure={setMeasure} sessions={sessions}
            recordWorkoutId={recordFor[measure]?.workoutId} />
        </>
      )}

      {strategy && <StrategyPicker strategy={strategy} />}

      {sessions.length > 0 && (
        <ul aria-label="Sessions" className="flex flex-col gap-1.5">
          {sessions.map((session) => (
            <li key={session.workoutId} className="flex items-center gap-2 rounded-[18px] bg-surface-2 px-3.5 py-2.5 text-[13px]">
              <span className="w-14 text-muted">{shortDay(localToday(new Date(session.completedAt)))}</span>
              <span className="flex-1">{describeSets(session.sets)}</span>
              <span className="text-muted">{rpeRange(session.sets)}</span>
            </li>
          ))}
        </ul>
      )}
    </ClientLayout>
  )
}

function Stat({ label, value, note, highlight }: { label: string; value: string; note: string; highlight?: boolean }) {
  return (
    <div className={`flex flex-col gap-1 rounded-[20px] p-3 ${highlight ? 'border border-lime/40 bg-lime/12' : 'bg-surface'}`}>
      <span className={`text-[11px] ${highlight ? 'text-lime' : 'text-muted'}`}>{label}</span>
      <b className="font-display text-xl">{value}</b>
      <span className="text-[11px] text-muted">{note}</span>
    </div>
  )
}

interface ChartProps {
  measure: Measure
  onMeasure: (measure: Measure) => void
  sessions: { workoutId: string; sets: Parameters<typeof volumeKg>[0] }[]
  recordWorkoutId: string | undefined
}

function HistoryChart({ measure, onMeasure, sessions, recordWorkoutId }: ChartProps) {
  const oldestFirst = sessions.slice(0, SESSIONS_SHOWN).reverse()
  const values = oldestFirst.map((session) =>
    measure === 'e1rm' ? estimatedOneRepMax(session.sets) ?? 0
      : measure === 'top' ? topSet(session.sets)?.weightKg ?? 0 : volumeKg(session.sets))
  const points = chartPoints(values, CHART_WIDTH, CHART_HEIGHT)
  const unit = measure === 'e1rm' ? 'kg estimated 1RM' : measure === 'top' ? 'kg top set' : 'kg volume'
  const first = values[0]
  const last = values.at(-1)!
  return (
    <section aria-label="Progress" className="flex flex-col gap-3 rounded-[28px] bg-surface p-4">
      <div role="group" aria-label="Measure" className="flex items-center gap-1.5">
        {(['e1rm', 'top', 'volume'] as Measure[]).map((option) => (
          <button key={option} type="button" aria-pressed={measure === option} onClick={() => onMeasure(option)}
            className={`h-8 rounded-full px-3 text-xs ${measure === option ? 'bg-chalk font-semibold text-ground' : 'bg-line'}`}>
            {LABELS[option]}
          </button>
        ))}
        <span className="ml-auto text-xs text-muted">{oldestFirst.length} sessions</span>
      </div>
      <svg width="100%" height={CHART_HEIGHT} viewBox={`0 0 ${CHART_WIDTH} ${CHART_HEIGHT}`} role="img"
        aria-label={`${LABELS[measure]} from ${formatNumber(first)} to ${formatNumber(last)} ${unit} over ${oldestFirst.length} sessions`}>
        {[14, 70, 126].map((y) => <line key={y} x1="0" y1={y} x2={CHART_WIDTH} y2={y} stroke="#2a2b30" strokeDasharray="3 4" />)}
        {points.length > 1 && (
          <polyline points={points.map((point) => `${point.x},${point.y}`).join(' ')} fill="none" stroke="#b2ee37"
            strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round" />
        )}
        {points.map((point, index) => {
          const isRecord = oldestFirst[index].workoutId === recordWorkoutId
          return isRecord
            ? <circle key={index} cx={point.x} cy={point.y} r="6" fill="#fcfcfc" stroke="#0f1012" strokeWidth="2" />
            : <circle key={index} cx={point.x} cy={point.y} r="3.5" fill="#b2ee37" />
        })}
      </svg>
      {recordWorkoutId && (
        <span className="inline-flex items-center gap-1.5 text-[11px] text-muted">
          <span className="size-2 rounded-full bg-chalk" />Personal record
        </span>
      )}
    </section>
  )
}

/** The strategy the engine uses, shown as the design's segmented choice; the goal decides it, so it is read-only. */
function StrategyPicker({ strategy }: { strategy: Strategy }) {
  return (
    <section aria-label="Progression strategy" className="flex flex-col gap-2">
      <span className="text-xs tracking-[0.08em] text-muted uppercase">Progression strategy</span>
      <div className="flex gap-1.5 rounded-[26px] bg-surface p-1">
        {(Object.keys(STRATEGY_LABELS) as Strategy[]).map((option) => (
          <span key={option} aria-current={option === strategy ? 'true' : undefined}
            className={`flex h-10 flex-1 items-center justify-center rounded-full text-[13px] ${
              option === strategy ? 'bg-lime font-semibold text-ground' : 'text-muted'}`}>
            {STRATEGY_LABELS[option]}
          </span>
        ))}
      </div>
      <span className="text-xs text-muted">Set by your goal and the kind of exercise. Change your goal in your profile.</span>
    </section>
  )
}
