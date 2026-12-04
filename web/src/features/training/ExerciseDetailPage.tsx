import { useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { ClientLayout } from '../../app/ClientLayout'
import { shortDay, localToday } from '../../shared/dates'
import { BackIcon, CameraIcon, HistoryIcon } from '../../shared/ui/icons'
import { useProfile } from '../account/api'
import { useExerciseHistory, useExercises, useStartWorkout, useSuggestion } from './api'
import { ExerciseIllustration } from './ExerciseIllustration'
import { describeSets, exerciseMeta, STRATEGY_LABELS, strategyFor } from './labels'
import { describeSuggestion, formatKg } from './prefill'

/**
 * Exercise detail (ui-design canvas: ExerciseDetail; FR-04, FR-08, FR-09): the default illustration, what the exercise
 * is, the next target the engine suggests and how it progresses, the client's record and last session, and a way to
 * start a workout with it. The "My machine" tab is the design's machine photos, which come with Media (future work);
 * the design's machine settings, execution cues and "Add to plan" have no backend and are left out.
 */
export function ExerciseDetailPage() {
  const { exerciseId = '' } = useParams()
  const exercises = useExercises()
  const exercise = exercises.data?.find((item) => item.id === exerciseId)
  const suggestion = useSuggestion(exerciseId)
  const history = useExerciseHistory(exerciseId)
  const profile = useProfile()
  const start = useStartWorkout()
  const navigate = useNavigate()
  const [tab, setTab] = useState<'illustration' | 'photos'>('illustration')

  if (exercises.isPending) {
    return <ClientLayout nav={false}><p className="text-muted">Loading…</p></ClientLayout>
  }
  if (!exercise) {
    return (
      <ClientLayout nav={false}>
        <p role="alert" className="text-danger">This exercise is not in the catalogue.</p>
        <Link to="/exercises" className="text-lime">Back to the exercises</Link>
      </ClientLayout>
    )
  }
  const described = suggestion.data ? describeSuggestion(suggestion.data) : null
  const last = history.data?.workouts[0]
  const record = history.data?.maxWeight

  return (
    <ClientLayout nav={false}>
      <div className="flex items-center justify-between">
        <Link to="/exercises" aria-label="Back to the exercises" className="flex size-11 items-center justify-center rounded-full bg-surface text-chalk">
          <BackIcon size={18} />
        </Link>
        <div role="group" aria-label="Show" className="flex gap-1 rounded-3xl bg-surface p-1">
          <TabButton on={tab === 'illustration'} onClick={() => setTab('illustration')}>Illustration</TabButton>
          <TabButton on={tab === 'photos'} onClick={() => setTab('photos')}>My machine</TabButton>
        </div>
        <Link to={`/exercises/${exercise.id}/history`} aria-label="History and records"
          className="flex size-11 items-center justify-center rounded-full bg-surface text-chalk">
          <HistoryIcon size={18} />
        </Link>
      </div>

      {tab === 'illustration' ? (
        <div className="relative flex h-[250px] items-center justify-center rounded-[32px] bg-[radial-gradient(80%_80%_at_50%_90%,#2a4a0e_0%,#17181b_72%)]">
          <ExerciseIllustration equipment={exercise.equipment} className="h-[180px] w-[240px]" />
          <span className="absolute top-3.5 left-3.5 inline-flex h-[26px] items-center rounded-full bg-ground/60 px-2.5 text-[11px] text-[#d4d4ce]">
            Default illustration
          </span>
        </div>
      ) : (
        <div className="flex h-[250px] flex-col items-center justify-center gap-2 rounded-[32px] border border-line bg-[repeating-linear-gradient(135deg,#1b1c1f_0_12px,#1f2023_12px_24px)] px-8 text-center">
          <span className="text-muted"><CameraIcon size={26} /></span>
          <b className="text-sm">Photos of your machine</b>
          <span className="text-xs text-muted">Seat and rack positions as photos come in a later version.</span>
        </div>
      )}

      <div className="flex flex-col gap-1">
        <span className="text-xs text-muted">{exerciseMeta(exercise, true)}</span>
        <h1 className="font-display text-[30px] font-bold tracking-[-0.02em]">{exercise.name}</h1>
      </div>

      <section aria-label="Next target" className="flex flex-col gap-2 rounded-3xl bg-surface p-3.5">
        <div className="flex items-center justify-between">
          <span className="text-xs tracking-[0.08em] text-muted uppercase">Next target</span>
          <span className="inline-flex h-6 items-center rounded-full bg-lime/14 px-2.5 text-xs font-semibold text-lime">
            {STRATEGY_LABELS[strategyFor(exercise, profile.data?.goal)]} progression
          </span>
        </div>
        {described ? (
          <b className="text-[15px]">{described.label}{described.target && <span className="text-lime"> · {described.target}</span>}</b>
        ) : (
          <span className="text-sm text-muted">Complete a workout with it, and the next weight is suggested here.</span>
        )}
      </section>

      {(record || last) && (
        <section aria-label="Your best and last" className="grid grid-cols-2 gap-2">
          <div className="flex flex-col gap-1 rounded-[20px] bg-surface p-3">
            <span className="text-[11px] text-muted">Max weight</span>
            <b className="font-display text-xl">{record ? formatKg(record.weightKg) : '—'}</b>
            <span className="text-[11px] text-muted">{record ? shortDay(localToday(new Date(record.achievedAt))) : ''}</span>
          </div>
          <div className="flex flex-col gap-1 rounded-[20px] bg-surface p-3">
            <span className="text-[11px] text-muted">Last session</span>
            <b className="text-sm">{last ? describeSets(last.sets) : '—'}</b>
            <span className="text-[11px] text-muted">{last ? shortDay(localToday(new Date(last.completedAt))) : ''}</span>
          </div>
        </section>
      )}

      {start.error && <p role="alert" className="text-sm text-danger">{start.error.message}</p>}
      <div className="mt-auto flex gap-2.5">
        <Link to={`/exercises/${exercise.id}/history`}
          className="flex h-[54px] flex-1 items-center justify-center rounded-full border-[1.5px] border-[#3a3b40] text-[15px] font-semibold">
          History
        </Link>
        <button type="button" disabled={start.isPending}
          onClick={() => start.mutate({ exerciseIds: [exercise.id] }, { onSuccess: (workout) => navigate(`/workouts/${workout.id}`) })}
          className="h-[54px] flex-1 rounded-full bg-lime text-[15px] font-bold text-ground disabled:opacity-60">
          Start now
        </button>
      </div>
    </ClientLayout>
  )
}

function TabButton({ on, onClick, children }: { on: boolean; onClick: () => void; children: string }) {
  return (
    <button type="button" aria-pressed={on} onClick={onClick}
      className={`h-9 rounded-full px-3.5 text-[13px] font-semibold ${on ? 'bg-chalk text-ground' : 'text-muted'}`}>
      {children}
    </button>
  )
}
