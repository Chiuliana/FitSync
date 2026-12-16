import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { ClientLayout } from '../../app/ClientLayout'
import { BackIcon, CameraIcon, DumbbellIcon, ForkIcon, ScaleIcon } from '../../shared/ui/icons'
import { usePrivacy } from '../today/api'
import type { PrivacySettings, VisibilityLevel } from '../today/types'
import { useBlock, useBlocks } from '../social/api'
import { useChangePrivacy } from './api'

type DataType = keyof PrivacySettings['visibility']

const TYPES: { type: DataType; label: string; icon: ReactNode }[] = [
  { type: 'WEIGHT', label: 'Body weight', icon: <ScaleIcon size={18} /> },
  { type: 'PHOTOS', label: 'Photos', icon: <CameraIcon size={18} /> },
  { type: 'WORKOUTS', label: 'Workouts', icon: <DumbbellIcon size={18} /> },
  { type: 'NUTRITION', label: 'Nutrition', icon: <ForkIcon size={18} /> },
]

const LEVELS: { level: VisibilityLevel; label: string }[] = [
  { level: 'PRIVATE', label: 'Private' },
  { level: 'COACH', label: 'Coach' },
  { level: 'FRIENDS', label: 'Friends' },
  { level: 'PUBLIC', label: 'Public' },
]

/**
 * Privacy (ui-design canvas: Privacy; FR-20): who sees each kind of data, saved at once, and a preview of what a
 * friend sees. The levels build on each other, as the backend's Proxy applies them: Friends includes the coach, and
 * Public includes friends. Photos keep their setting for when photos arrive (Media is future work).
 */
export function PrivacyPage() {
  const privacy = usePrivacy()
  const change = useChangePrivacy()
  const visibility = privacy.data?.visibility

  return (
    <ClientLayout nav={false}>
      <header className="flex items-center gap-3">
        <Link to="/me" aria-label="Back to profile" className="flex size-11 items-center justify-center rounded-full bg-surface text-chalk">
          <BackIcon size={18} />
        </Link>
        <h1 className="font-display flex-1 text-2xl font-bold">Privacy</h1>
      </header>
      <p className="text-sm leading-normal text-muted">
        Choose who sees each type of data on your profile. A coach you accepted sees your progress in their coaching screens
        whatever you choose here, until one of you ends the coaching.
      </p>
      {privacy.isError && <p role="alert" className="text-danger">{privacy.error.message}</p>}
      {change.error && <p role="alert" className="text-sm text-danger">{change.error.message}</p>}

      {visibility && (
        <>
          <div className="flex flex-col gap-2.5">
            {TYPES.map((item) => (
              <section key={item.type} aria-label={item.label} className="flex flex-col gap-2.5 rounded-3xl bg-surface p-3.5">
                <div className="flex items-center gap-2.5">
                  <span className="flex size-9 items-center justify-center rounded-full bg-line text-lime">{item.icon}</span>
                  <b className="flex-1 text-[15px]">{item.label}</b>
                  <span className="text-xs text-muted">
                    Visible to: {LEVELS.find((level) => level.level === visibility[item.type])?.label}
                  </span>
                </div>
                <div role="group" aria-label={`Who sees your ${item.label.toLowerCase()}`}
                  className="grid grid-cols-4 gap-1 rounded-[22px] bg-ground p-1">
                  {LEVELS.map((level) => {
                    const on = visibility[item.type] === level.level
                    return (
                      <button key={level.level} type="button" aria-pressed={on} disabled={change.isPending}
                        onClick={() => !on && change.mutate({ dataType: item.type, level: level.level })}
                        className={`h-9 rounded-full text-xs font-semibold ${on ? 'bg-lime text-ground' : 'text-muted'}`}>
                        {level.label}
                      </button>
                    )
                  })}
                </div>
              </section>
            ))}
          </div>

          <section aria-label="What a friend sees" className="flex flex-col gap-2 rounded-3xl border border-dashed border-[#3a3b40] p-3.5">
            <span className="text-xs tracking-[0.08em] text-muted uppercase">Preview · what a friend sees</span>
            <div className="flex flex-wrap gap-1.5">
              {TYPES.map((item) => {
                const shown = visibility[item.type] === 'FRIENDS' || visibility[item.type] === 'PUBLIC'
                return (
                  <span key={item.type} className={`inline-flex h-[30px] items-center rounded-full px-3 text-xs font-semibold ${
                    shown ? 'bg-lime/14 text-lime' : 'bg-surface text-muted'}`}>
                    {shown ? `✓ ${item.label} visible` : `— ${item.label} hidden`}
                  </span>
                )
              })}
            </div>
          </section>
        </>
      )}
      <BlockedList />
    </ClientLayout>
  )
}

/** The people the client blocked, each with Unblock (FR-19). */
function BlockedList() {
  const blocks = useBlocks()
  const block = useBlock()
  return (
    <section aria-labelledby="blocked-title" className="flex flex-col gap-2 rounded-3xl bg-surface p-3.5">
      <h2 id="blocked-title" className="text-[15px] font-semibold">Blocked</h2>
      {blocks.data && blocks.data.length === 0 && <p className="text-sm text-muted">You have not blocked anyone.</p>}
      {(blocks.data ?? []).map((entry) => (
        <div key={entry.userId} className="flex items-center gap-2 text-sm">
          <span className="flex-1 truncate">{entry.email ?? 'A former user'}</span>
          <button type="button" disabled={block.isPending} onClick={() => block.mutate({ userId: entry.userId, block: false })}
            className="h-9 rounded-full bg-line px-3.5 text-xs disabled:opacity-60">Unblock</button>
        </div>
      ))}
      {block.error && <p role="alert" className="text-sm text-danger">{block.error.message}</p>}
    </section>
  )
}
