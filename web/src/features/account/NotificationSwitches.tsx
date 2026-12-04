import { Link } from 'react-router'
import { useChangeNotificationPreferences, useNotificationPreferences } from './api'

type ChannelName = 'IN_APP' | 'EMAIL'

/** The design's four rows; "Challenges" covers both the invitation and the result. */
const ROWS: { label: string; types: string[] }[] = [
  { label: 'Progression suggestions', types: ['PROGRESSION_SUGGESTION'] },
  { label: 'Personal records', types: ['PERSONAL_RECORD'] },
  { label: 'New plan from coach', types: ['NEW_PLAN'] },
  { label: 'Challenges', types: ['CHALLENGE_INVITATION', 'CHALLENGE_FINISHED'] },
]
const CHANNELS: { name: ChannelName; label: string }[] = [
  { name: 'IN_APP', label: 'in the app' },
  { name: 'EMAIL', label: 'by email' },
]

/**
 * Notification preferences (ui-design canvas: Profile; FR-25): one switch per kind of notification and channel. A
 * change is saved at once; the backend sends a notification only on the channels left on.
 */
export function NotificationSwitches() {
  const preferences = useNotificationPreferences()
  const change = useChangeNotificationPreferences()

  const isOn = (types: string[], channel: ChannelName) =>
    types.every((type) => preferences.data?.[type]?.[channel] ?? true)

  const toggle = (types: string[], channel: ChannelName) => {
    const on = !isOn(types, channel)
    change.mutate(Object.fromEntries(types.map((type) => [type, { [channel]: on }])))
  }

  return (
    <section aria-labelledby="channels-title" className="flex flex-col gap-2 rounded-3xl bg-surface p-3.5">
      <div className="grid grid-cols-[1fr_56px_56px] text-[11px] tracking-[0.06em] text-muted uppercase">
        <h2 id="channels-title" className="text-[15px] font-semibold tracking-normal text-chalk normal-case">Notifications</h2>
        <span className="self-end text-center">In-app</span>
        <span className="self-end text-center">Email</span>
      </div>
      {ROWS.map((row) => (
        <div key={row.label} className="grid h-[38px] grid-cols-[1fr_56px_56px] items-center text-sm">
          <span>{row.label}</span>
          {CHANNELS.map((channel) => {
            const on = isOn(row.types, channel.name)
            return (
              <button key={channel.name} type="button" role="switch" aria-checked={on}
                aria-label={`${row.label} ${channel.label}`}
                disabled={!preferences.data || change.isPending}
                onClick={() => toggle(row.types, channel.name)}
                className={`relative h-[22px] w-[38px] justify-self-center rounded-full transition-colors disabled:opacity-60 ${on ? 'bg-lime' : 'bg-line'}`}>
                <span className={`absolute top-[3px] size-4 rounded-full bg-ground transition-all ${on ? 'left-[19px]' : 'left-[3px]'}`} />
              </button>
            )
          })}
        </div>
      ))}
      {preferences.isError && <p role="alert" className="text-xs text-danger">Your notification settings could not be loaded.</p>}
      {change.isError && <p role="alert" className="text-xs text-danger">{change.error.message}</p>}
      <span className="text-xs text-muted">Changes are saved at once.</span>
      <Link to="/notifications" className="text-sm font-semibold text-lime">See your notifications ›</Link>
    </section>
  )
}
