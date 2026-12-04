import { useState, type ReactNode } from 'react'
import { useAuth } from '../../shared/auth/AuthContext'
import { DownloadIcon, ListIcon, LogoMark, ShieldIcon, UsersIcon } from '../../shared/ui/icons'
import { useExercises } from '../training/api'
import { BODY_PARTS, exerciseMeta } from '../training/labels'

/**
 * The administrator's first screen (ui-design canvas: AdminUsers, AdminCatalog; FR-02, FR-29). In Phase 1 the Admin
 * role exists in security only: an administrator signs in, is kept out of every client and coach endpoint, and can
 * read the exercise catalogue, which comes from a Flyway seed. Managing users and roles, editing the catalogue,
 * moderation and GDPR requests are the administration UI of Phase 2, shown in the sidebar as "later".
 */
export function AdminHomePage() {
  const { session, signOut } = useAuth()
  const exercises = useExercises()
  const [part, setPart] = useState(BODY_PARTS[0].label)
  const [words, setWords] = useState('')
  const groups = BODY_PARTS.find((option) => option.label === part)?.groups ?? null
  const shown = (exercises.data ?? []).filter((exercise) => (groups === null || groups.includes(exercise.muscleGroup))
    && exercise.name.toLowerCase().includes(words.trim().toLowerCase()))
  const name = (session?.email ?? '').split('@')[0]

  return (
    <div className="flex min-h-dvh flex-wrap">
      <aside className="flex max-w-full flex-[1_1_220px] flex-col gap-1.5 border-r border-[#222327] bg-[#141517] px-5 py-7">
        <div className="flex items-center gap-2.5 px-2 pb-6">
          <span className="text-lime"><LogoMark /></span>
          <b className="font-display text-xl tracking-[-0.02em]">FitSync</b>
          <span className="ml-auto inline-flex h-[22px] items-center rounded-full bg-chalk px-2 text-[11px] font-semibold text-ground">Admin</span>
        </div>
        <nav aria-label="Main" className="flex flex-col gap-1.5">
          <span aria-current="page" className="flex h-11 items-center gap-2.5 rounded-full bg-lime px-3.5 text-sm font-semibold text-ground">
            <ListIcon size={18} />Catalog
          </span>
          <Later icon={<UsersIcon size={18} />}>Users &amp; roles</Later>
          <Later icon={<ShieldIcon size={18} />}>Moderation</Later>
          <Later icon={<DownloadIcon size={18} />}>GDPR requests</Later>
        </nav>
        <div className="mt-auto flex flex-wrap items-center gap-2.5 rounded-[22px] bg-surface p-3">
          <span className="flex size-9 shrink-0 items-center justify-center rounded-full bg-line text-[13px] font-semibold">
            {name.slice(0, 2).toUpperCase()}
          </span>
          <span className="flex min-w-[96px] flex-1 flex-col">
            <b className="truncate text-[13px]">{name}</b>
            <span className="text-xs whitespace-nowrap text-muted">Administrator</span>
          </span>
          <button type="button" onClick={signOut} className="ml-auto h-9 shrink-0 rounded-full border border-line px-3 text-xs">Sign out</button>
        </div>
      </aside>

      <main className="flex min-w-0 flex-[999_1_560px] flex-col gap-6 px-[clamp(16px,3vw,40px)] py-8">
        <header className="flex flex-wrap items-end justify-between gap-4">
          <div className="flex flex-col gap-1">
            <span className="text-[13px] text-muted">Administration</span>
            <h1 className="font-display text-4xl font-bold tracking-[-0.02em]">Catalog</h1>
          </div>
          <span className="inline-flex h-10 items-center rounded-full bg-surface px-4 text-[13px]">
            Exercises · {exercises.data?.length ?? '…'}
          </span>
        </header>

        <section aria-label="About this role" className="flex flex-col gap-2 rounded-[28px] border border-lime/35 bg-surface p-5">
          <h2 className="text-lg font-semibold">What the administrator can do</h2>
          <ul className="flex list-disc flex-col gap-1 pl-5 text-sm text-[#d4d4ce]">
            <li>Sign in with the Admin role. Administrators are created by the system: nobody can register as one.</li>
            <li>Read the exercise catalogue, which is loaded from the database seed.</li>
            <li>Nothing else: every client and coach screen refuses this role, so an administrator never sees a client’s data.</li>
          </ul>
          <p className="text-[13px] text-muted">
            Managing users and roles, editing the catalogues, moderation and GDPR requests come in a later version.
          </p>
        </section>

        <section aria-label="Exercises" className="flex flex-col gap-3 rounded-[28px] bg-[#17181b] p-5">
          <div className="flex flex-wrap items-center gap-1.5">
            {BODY_PARTS.map((option) => (
              <button key={option.label} type="button" aria-pressed={part === option.label} onClick={() => setPart(option.label)}
                className={`h-[34px] rounded-full px-3.5 text-[13px] ${part === option.label ? 'bg-chalk font-semibold text-ground' : 'bg-[#1e1f23]'}`}>
                {option.label}
              </button>
            ))}
            <input type="search" value={words} onChange={(event) => setWords(event.target.value)} placeholder="Search exercises"
              aria-label="Search exercises"
              className="ml-auto h-[34px] w-56 max-w-full rounded-full border border-line bg-ground px-4 text-sm text-chalk outline-none focus:border-lime" />
          </div>
          {exercises.isError && <p role="alert" className="text-danger">{exercises.error.message}</p>}
          <div className="overflow-x-auto">
            <table className="w-full min-w-[460px] border-separate border-spacing-y-1.5 text-sm">
              <thead>
                <tr className="text-left text-xs text-muted">
                  <th className="px-3 font-medium">Exercise</th>
                  <th className="font-medium">Muscle · equipment · type</th>
                  <th className="pr-3 text-right font-medium">Weight step</th>
                </tr>
              </thead>
              <tbody>
                {shown.map((exercise) => (
                  <tr key={exercise.id} className="bg-[#1e1f23]">
                    <td className="rounded-l-[18px] p-3 font-semibold">{exercise.name}</td>
                    <td className="text-muted">{exerciseMeta(exercise)}</td>
                    <td className="rounded-r-[18px] pr-3 text-right">{exercise.weightStepKg} kg</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          {exercises.data && shown.length === 0 && <p className="text-sm text-muted">No exercise matches.</p>}
        </section>
      </main>
    </div>
  )
}

function Later({ icon, children }: { icon: ReactNode; children: ReactNode }) {
  return (
    <span aria-disabled="true" className="flex h-11 items-center gap-2.5 rounded-full px-3.5 text-sm text-muted">
      {icon}{children}<span className="ml-auto text-[11px]">later</span>
    </span>
  )
}
