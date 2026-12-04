import { useState, type ReactNode } from 'react'
import { Link, useNavigate } from 'react-router'
import { localToday } from '../../shared/dates'
import { BackIcon, DropIcon, DumbbellIcon, PulseIcon } from '../../shared/ui/icons'
import { useDashboard } from '../today/api'
import { useProfile, useSaveProfile, useTargetChoice } from './api'
import { birthDateFor, bmr, type Body } from './bmr'
import type { ActivityLevel, Formula, Goal, Profile, Sex } from './types'

const FORMULAS: { formula: Formula; label: string; note: string }[] = [
  { formula: 'MIFFLIN_ST_JEOR', label: 'Mifflin–St Jeor', note: 'Recommended for most people' },
  { formula: 'HARRIS_BENEDICT', label: 'Harris–Benedict', note: 'Classic, revised 1984' },
  { formula: 'KATCH_MCARDLE', label: 'Katch–McArdle', note: 'Uses your body-fat %' },
]

/** What each goal changes, as the backend does it: the calorie target and the progression strategy (FR-09, FR-12). */
const GOALS: { goal: Goal; label: string; note: string; icon: ReactNode }[] = [
  { goal: 'CUT', label: 'Lose weight', note: 'Calorie deficit · RPE-based progression', icon: <DropIcon size={22} /> },
  { goal: 'BULK', label: 'Build muscle', note: 'Calorie surplus · linear progression', icon: <DumbbellIcon size={22} /> },
  { goal: 'MAINTAIN', label: 'Maintain', note: 'Maintenance calories · double progression', icon: <PulseIcon size={22} /> },
]

const ACTIVITY: { level: ActivityLevel; label: string }[] = [
  { level: 'SEDENTARY', label: 'Sedentary' },
  { level: 'LIGHT', label: 'Light' },
  { level: 'MODERATE', label: 'Moderate' },
  { level: 'ACTIVE', label: 'Active' },
  { level: 'VERY_ACTIVE', label: 'Very active' },
]

interface Choices extends Body {
  formula: Formula
  goal: Goal
  activityLevel: ActivityLevel
}

/**
 * Onboarding (ui-design canvas: ProfileSetup, Onboarding; FR-03, FR-12): step 2, the body data and the calorie
 * formula with a preview of each formula's BMR; step 3, the goal and the activity level. Finishing saves the profile,
 * today's weight and the target. The same screens edit the profile later (from Profile), filled in with what is saved.
 */
export function OnboardingPage() {
  const today = localToday()
  const profile = useProfile()
  const target = useTargetChoice()
  const dashboard = useDashboard(today)
  if (profile.isPending || target.isPending || dashboard.isPending) {
    return <main className="mx-auto max-w-[390px] px-5 pt-6 text-muted">Loading…</main>
  }
  const latestKg = dashboard.data?.weight?.kg ?? null
  return (
    <OnboardingSteps today={today} profile={profile.data ?? null} latestKg={latestKg}
      initial={initialChoices(profile.data ?? null, target.data ?? null, latestKg)} />
  )
}

function initialChoices(profile: Profile | null, target: { formula: Formula; bodyFatPercent: number | null } | null,
                        latestKg: number | null): Choices {
  return {
    sex: profile?.sex ?? 'FEMALE',
    age: profile?.age ?? 30,
    heightCm: profile?.heightCm ?? 170,
    weightKg: latestKg ?? 70,
    bodyFatPercent: target?.bodyFatPercent ?? 20,
    formula: target?.formula ?? 'MIFFLIN_ST_JEOR',
    goal: profile?.goal ?? 'MAINTAIN',
    activityLevel: profile?.activityLevel ?? 'MODERATE',
  }
}

interface StepsProps {
  today: string
  profile: Profile | null
  latestKg: number | null
  initial: Choices
}

function OnboardingSteps({ today, profile, latestKg, initial }: StepsProps) {
  const navigate = useNavigate()
  const save = useSaveProfile()
  const editing = profile !== null
  const [step, setStep] = useState<2 | 3>(2)
  const [choices, setChoices] = useState(initial)
  const set = (change: Partial<Choices>) => setChoices((now) => ({ ...now, ...change }))

  function finish() {
    const weightChanged = latestKg === null || choices.weightKg !== latestKg
    save.mutate({
      profile: {
        // An unchanged age keeps the exact birth date already saved.
        birthDate: profile && profile.age === choices.age ? profile.birthDate : birthDateFor(choices.age, today),
        sex: choices.sex,
        heightCm: choices.heightCm,
        activityLevel: choices.activityLevel,
        goal: choices.goal,
      },
      weighIn: weightChanged ? { date: today, kg: choices.weightKg } : null,
      formula: choices.formula,
      bodyFatPercent: choices.formula === 'KATCH_MCARDLE' ? choices.bodyFatPercent : null,
    }, { onSuccess: () => navigate(editing ? '/me' : '/', { replace: true }) })
  }

  return (
    <main className="relative mx-auto flex min-h-dvh max-w-[390px] flex-col gap-3.5 overflow-hidden px-5 pt-6 pb-7">
      {step === 3 && (
        <div aria-hidden="true" className="absolute inset-0 bg-[radial-gradient(120%_60%_at_50%_0%,#2b3a12_0%,#0f1012_60%)]" />
      )}
      <div className="relative flex items-center justify-between">
        {step === 2 ? (
          <Link to={editing ? '/me' : '/'} aria-label={editing ? 'Back to profile' : 'Later'}
            className="flex size-11 items-center justify-center rounded-full bg-surface text-chalk">
            <BackIcon size={18} />
          </Link>
        ) : (
          <button type="button" aria-label="Back" onClick={() => setStep(2)}
            className="flex size-11 items-center justify-center rounded-full bg-white/8 text-chalk">
            <BackIcon size={18} />
          </button>
        )}
        <div className="flex gap-1.5" role="img" aria-label={`Step ${step} of 3`}>
          {[1, 2, 3].map((dot) => (
            <span key={dot} className={`h-1 w-[22px] rounded-sm ${dot <= step ? 'bg-chalk' : 'bg-white/25'}`} />
          ))}
        </div>
        <span className="w-11 text-right text-[13px] text-muted">{step}/3</span>
      </div>

      {step === 2 ? (
        <BodyStep choices={choices} set={set} onNext={() => setStep(3)} />
      ) : (
        <GoalStep choices={choices} set={set} editing={editing} saving={save.isPending}
          error={save.error?.message} onFinish={finish} />
      )}
    </main>
  )
}

interface StepProps {
  choices: Choices
  set: (change: Partial<Choices>) => void
}

function BodyStep({ choices, set, onNext }: StepProps & { onNext: () => void }) {
  return (
    <>
      <h1 className="font-display mt-1.5 text-[30px] leading-[1.1] font-bold tracking-[-0.02em]">Tell us about<br />your body</h1>
      <p className="text-sm leading-normal text-muted">Used only to calculate your calorie and macro targets.</p>

      <div role="group" aria-label="Sex" className="flex gap-1 rounded-[26px] bg-surface p-1">
        {(['MALE', 'FEMALE'] as Sex[]).map((sex) => (
          <button key={sex} type="button" aria-pressed={choices.sex === sex} onClick={() => set({ sex })}
            className={`h-11 flex-1 rounded-full text-sm font-semibold ${
              choices.sex === sex ? 'bg-chalk text-ground' : 'text-muted'}`}>
            {sex === 'MALE' ? 'Male' : 'Female'}
          </button>
        ))}
      </div>

      <div className="grid grid-cols-3 gap-2">
        <Counter label="Age" unit="years" value={choices.age} text={String(choices.age)} min={14} max={100} step={1}
          onChange={(age) => set({ age })} />
        <Counter label="Height" unit="cm" value={choices.heightCm} text={String(choices.heightCm)} min={100} max={250}
          step={1} onChange={(heightCm) => set({ heightCm })} />
        <Counter label="Weight" unit="kg" value={choices.weightKg} text={choices.weightKg.toFixed(1)} min={30}
          max={300} step={0.5} onChange={(weightKg) => set({ weightKg })} />
      </div>

      <div role="group" aria-label="Calorie formula" className="flex flex-col gap-2">
        <span className="text-xs tracking-[0.08em] text-muted uppercase">Calorie formula</span>
        {FORMULAS.map((option) => {
          const on = option.formula === choices.formula
          return (
            <button key={option.formula} type="button" aria-pressed={on} onClick={() => set({ formula: option.formula })}
              className={`flex h-[60px] items-center justify-between rounded-3xl border-[1.5px] px-[18px] text-chalk ${
                on ? 'border-lime bg-lime/10' : 'border-transparent bg-surface'}`}>
              <span className="flex flex-col items-start gap-0.5">
                <b className="text-sm">{option.label}</b>
                <span className={`text-xs ${on ? 'text-[#d4f58e]' : 'text-muted'}`}>{option.note}</span>
              </span>
              <span className="text-sm font-bold">{Math.round(bmr(option.formula, choices)).toLocaleString('en-US')} kcal</span>
            </button>
          )
        })}
        {choices.formula === 'KATCH_MCARDLE' && (
          <div className="flex items-center justify-between rounded-3xl bg-surface px-[18px] py-2.5">
            <span className="text-sm">Body fat</span>
            <span className="flex items-center gap-2">
              <RoundButton label="Less body fat" onClick={() => set({ bodyFatPercent: Math.max(3, choices.bodyFatPercent - 1) })}>−</RoundButton>
              <output aria-label="Body fat" className="w-12 text-center font-bold">{choices.bodyFatPercent}%</output>
              <RoundButton label="More body fat" onClick={() => set({ bodyFatPercent: Math.min(70, choices.bodyFatPercent + 1) })}>+</RoundButton>
            </span>
          </div>
        )}
        <span className="text-xs text-muted">Basal rate at rest; your target also counts your activity and goal.</span>
      </div>

      <button type="button" onClick={onNext}
        className="mt-auto h-14 rounded-full bg-chalk text-base font-semibold text-ground">
        Next · choose goal
      </button>
    </>
  )
}

interface GoalStepProps extends StepProps {
  editing: boolean
  saving: boolean
  error: string | undefined
  onFinish: () => void
}

function GoalStep({ choices, set, editing, saving, error, onFinish }: GoalStepProps) {
  return (
    <>
      <h1 className="font-display relative mt-6 text-center text-[32px] leading-[1.1] font-bold tracking-[-0.02em]">
        What is your<br />main goal?
      </h1>
      <p className="relative mb-3 text-center text-sm leading-normal text-muted">
        Your goal sets the calorie target and how the next weights are suggested.
      </p>
      <div role="group" aria-label="Goal" className="relative flex flex-col gap-3">
        {GOALS.map((option) => {
          const on = option.goal === choices.goal
          return (
            <button key={option.goal} type="button" aria-pressed={on} onClick={() => set({ goal: option.goal })}
              className={`flex h-[72px] w-full items-center gap-3.5 rounded-full border-[1.5px] px-2.5 text-chalk ${
                on ? 'border-lime bg-lime/10' : 'border-transparent bg-surface'}`}>
              <span className="flex size-[52px] items-center justify-center rounded-full bg-line text-lime">{option.icon}</span>
              <span className="flex flex-1 flex-col gap-0.5 text-left">
                <span className="text-base font-semibold">{option.label}</span>
                <span className={`text-xs ${on ? 'text-[#d4f58e]' : 'text-muted'}`}>{option.note}</span>
              </span>
              <span aria-hidden="true" className={`mr-1.5 flex size-8 items-center justify-center rounded-full text-lg ${
                on ? 'bg-lime text-ground' : 'border border-[#3a3b40] text-muted'}`}>›</span>
            </button>
          )
        })}
      </div>
      <div role="group" aria-label="Activity level" className="relative mt-4 flex flex-col gap-2.5">
        <span className="text-xs tracking-[0.08em] text-muted uppercase">Activity level</span>
        <div className="flex flex-wrap gap-2">
          {ACTIVITY.map((option) => {
            const on = option.level === choices.activityLevel
            return (
              <button key={option.level} type="button" aria-pressed={on} onClick={() => set({ activityLevel: option.level })}
                className={`h-9 rounded-full px-3.5 text-[13px] ${on ? 'bg-chalk font-semibold text-ground' : 'bg-[#222327]'}`}>
                {option.label}
              </button>
            )
          })}
        </div>
      </div>
      {error && <p role="alert" className="relative text-sm text-danger">{error}</p>}
      <button type="button" disabled={saving} onClick={onFinish}
        className="relative mt-auto h-14 rounded-full bg-lime text-base font-semibold text-ground disabled:opacity-60">
        {saving ? 'Saving…' : editing ? 'Save changes' : 'Finish'}
      </button>
    </>
  )
}

interface CounterProps {
  label: string
  unit: string
  value: number
  text: string
  min: number
  max: number
  step: number
  onChange: (value: number) => void
}

function Counter({ label, unit, value, text, min, max, step, onChange }: CounterProps) {
  // Rounded to the step, so 0.5 kg steps add up exactly.
  const move = (by: number) => onChange(Math.min(max, Math.max(min, Math.round((value + by) / step) * step)))
  return (
    <div className="flex flex-col items-center gap-1.5 rounded-3xl bg-surface px-1.5 py-3">
      <span className="text-xs text-muted">{label}</span>
      <output aria-label={label} className="font-display text-[28px] leading-none font-bold">{text}</output>
      <span className="text-[11px] text-muted">{unit}</span>
      <span className="flex gap-1.5">
        <RoundButton label={`Decrease ${label.toLowerCase()}`} onClick={() => move(-step)}>−</RoundButton>
        <RoundButton label={`Increase ${label.toLowerCase()}`} onClick={() => move(step)}>+</RoundButton>
      </span>
    </div>
  )
}

function RoundButton({ label, onClick, children }: { label: string; onClick: () => void; children: string }) {
  return (
    <button type="button" aria-label={label} onClick={onClick}
      className="size-10 rounded-full bg-line text-lg text-chalk">{children}</button>
  )
}
