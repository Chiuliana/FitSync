import { Link } from 'react-router'
import { CloseIcon, TrophyIcon } from '../../shared/ui/icons'
import { useProfile } from '../account/api'
import { useMyCoaches, usePrivacy } from '../today/api'
import { useExerciseHistories, useMySessionComments, useSuggestions } from './api'
import { formatNumber, STRATEGY_LABELS, strategyFor, topSet, volumeKg, working } from './labels'
import { formatKg } from './prefill'
import { WorkoutLog } from './WorkoutLog'
import type { Exercise, Suggestion, Workout } from './types'

const VISIBILITY: Record<string, string> = { PRIVATE: 'Only you', COACH: 'Coach', FRIENDS: 'Friends', PUBLIC: 'Public' }

const REASON_CHIPS: Record<Suggestion['reason'], { label: string; className: string }> = {
  INCREASE: { label: 'Increase', className: 'bg-lime text-ground' },
  HOLD: { label: 'Hold', className: 'bg-line text-chalk' },
  DELOAD: { label: 'Deload', className: 'bg-lime/10 text-olive-text' },
  TOO_HARD: { label: 'Too hard', className: 'bg-lime/10 text-olive-text' },
}

/**
 * Workout complete (ui-design canvas: WorkoutComplete; FR-08, FR-09, FR-18): duration, volume and sets, the new
 * personal records (the maximum-weight record now belongs to this workout), and the engine's suggestion for each
 * exercise with the strategy behind it; a coach reviews them first. Who sees the workout is the privacy setting,
 * changed in Privacy.
 */
export function WorkoutSummary({ workout, catalogue }: { workout: Workout; catalogue: Map<string, Exercise> }) {
  const exerciseIds = [...new Set(workout.exercises.map((exercise) => exercise.exerciseId))]
  const suggestions = useSuggestions(exerciseIds)
  const histories = useExerciseHistories(exerciseIds)
  const profile = useProfile()
  const coaches = useMyCoaches()
  const privacy = usePrivacy()
  const sets = workout.exercises.flatMap((exercise) => exercise.sets)
  const minutes = workout.completedAt
    ? Math.max(1, Math.round((new Date(workout.completedAt).getTime() - new Date(workout.startedAt).getTime()) / 60000))
    : 0
  const records = exerciseIds.flatMap((exerciseId, index) => {
    const record = histories[index]?.data?.maxWeight
    return record && record.workoutId === workout.id ? [`${catalogue.get(exerciseId)?.name ?? 'Exercise'} ${formatKg(record.weightKg)}`] : []
  })
  const coached = coaches.data?.some((link) => link.status === 'ACTIVE') ?? false
  const finished = workout.completedAt ? new Date(workout.completedAt) : new Date()

  return (
    <main className="relative mx-auto flex min-h-dvh max-w-[390px] flex-col gap-3.5 overflow-hidden px-4 pt-6 pb-6">
      <div aria-hidden="true"
        className="absolute -top-36 -right-16 -left-16 h-[420px] bg-[radial-gradient(60%_60%_at_50%_40%,rgba(178,238,55,0.35)_0%,rgba(15,16,18,0)_70%)]" />
      <div className="relative flex items-center justify-between">
        <Link to="/" aria-label="Close" className="flex size-11 items-center justify-center rounded-full bg-white/8 text-chalk">
          <CloseIcon size={18} />
        </Link>
        <span className="text-[13px] text-muted">
          {finished.toLocaleDateString('en-GB', { weekday: 'short', day: 'numeric', month: 'short' })} ·{' '}
          {finished.toLocaleTimeString('en-GB', { hour: '2-digit', minute: '2-digit' })}
        </span>
      </div>
      <div className="relative mt-1 flex flex-col gap-1.5 text-center">
        <span className="text-[13px] font-semibold tracking-[0.08em] text-lime uppercase">Workout complete</span>
        <h1 className="font-display text-[40px] leading-none font-extrabold tracking-[-0.03em]">{workout.notes ?? 'Well done!'}</h1>
      </div>

      <section aria-label="Totals" className="relative grid grid-cols-3 gap-2">
        <Total label="Duration" value={`${minutes} min`} />
        <Total label="Volume" value={`${formatNumber(volumeKg(sets))} kg`} />
        <Total label="Sets" value={String(working(sets).length)} />
      </section>

      {records.length > 0 && (
        <section aria-label="Personal records" className="relative flex items-center gap-3.5 rounded-3xl bg-lime p-4 text-ground">
          <span aria-hidden="true" className="flex size-12 items-center justify-center rounded-full bg-ground text-lime">
            <TrophyIcon size={22} />
          </span>
          <span className="flex flex-1 flex-col gap-0.5">
            <b className="text-[15px]">{records.length} personal {records.length === 1 ? 'record' : 'records'}</b>
            <span className="text-[13px]">{records.join(' · ')}</span>
          </span>
        </section>
      )}

      <WorkoutLog workout={workout} catalogue={catalogue} />
      <CoachComments workoutId={workout.id} />

      <div className="relative flex items-baseline justify-between">
        <h2 className="text-base font-semibold">Next session</h2>
        {coached && <span className="text-xs text-muted">Sent to your coach for review</span>}
      </div>
      <ul aria-label="Next session" className="relative flex flex-col gap-2">
        {exerciseIds.map((exerciseId, index) => {
          const exercise = catalogue.get(exerciseId)
          const suggestion = suggestions[index]?.data
          const top = topSet(workout.exercises.filter((item) => item.exerciseId === exerciseId).flatMap((item) => item.sets))
          const chip = suggestion ? REASON_CHIPS[suggestion.reason] : null
          return (
            <li key={exerciseId} className="flex items-center gap-3 rounded-[22px] bg-surface px-3.5 py-3">
              <span className="flex flex-1 flex-col gap-0.5">
                <b className="text-sm">{exercise?.name ?? 'Exercise'}</b>
                <span className="text-xs text-muted">
                  {exercise && `${STRATEGY_LABELS[strategyFor(exercise, profile.data?.goal)]} · `}
                  {suggestion ? `${top ? `${Number(top.weightKg.toFixed(3))} → ` : ''}${formatKg(suggestion.proposedWeightKg)} × ${suggestion.proposedReps}` : 'No suggestion'}
                </span>
              </span>
              {chip && <span className={`inline-flex h-7 items-center rounded-full px-2.5 text-xs font-semibold ${chip.className}`}>{chip.label}</span>}
            </li>
          )
        })}
      </ul>

      {privacy.data && (
        <Link to="/me/privacy" className="relative flex items-center justify-between rounded-[22px] border border-line px-3.5 py-3">
          <span className="flex flex-col gap-0.5">
            <b className="text-sm">Who sees this workout</b>
            <span className="text-xs text-muted">Workouts visibility: {VISIBILITY[privacy.data.visibility.WORKOUTS]}</span>
          </span>
          <span className="text-[13px] text-lime">Change</span>
        </Link>
      )}

      <Link to="/" className="relative mt-auto flex h-14 items-center justify-center rounded-full bg-chalk text-base font-semibold text-ground">
        Done
      </Link>
    </main>
  )
}

function Total({ label, value }: { label: string; value: string }) {
  return (
    <div className="flex flex-col gap-0.5 rounded-[20px] bg-surface p-3">
      <span className="text-[11px] text-muted">{label}</span>
      <b className="font-display text-xl">{value}</b>
    </div>
  )
}

/** What the coach wrote about this session (FR-18); nothing when there is no comment. */
function CoachComments({ workoutId }: { workoutId: string }) {
  const comments = useMySessionComments()
  const own = (comments.data ?? []).filter((comment) => comment.workoutId === workoutId)
  if (own.length === 0) {
    return null
  }
  return (
    <section aria-labelledby="coach-comments-title" className="flex flex-col gap-2 rounded-3xl bg-surface p-3.5">
      <h2 id="coach-comments-title" className="text-[15px] font-semibold">From your coach</h2>
      {own.map((comment) => (
        <p key={comment.id} className="rounded-2xl bg-surface-2 px-3.5 py-2.5 text-[13px] leading-snug">
          {comment.text}
          <span className="mt-1 block text-[11px] text-muted">— {comment.coachEmail?.split('@')[0] ?? 'your coach'}</span>
        </p>
      ))}
    </section>
  )
}
