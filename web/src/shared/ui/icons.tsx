import type { ReactNode } from 'react'

/** The stroke icons of the design (ui-design canvas), drawn in the text colour. All are decoration: aria-hidden. */

interface IconProps {
  size?: number
}

function Stroke({ size = 20, children }: IconProps & { children: ReactNode }) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth={2}
      strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      {children}
    </svg>
  )
}

export function HomeIcon(props: IconProps) {
  return <Stroke {...props}><path d="M3 11l9-7 9 7v9a1 1 0 0 1-1 1h-5v-6h-6v6H4a1 1 0 0 1-1-1z" /></Stroke>
}

export function BellIcon(props: IconProps) {
  return <Stroke {...props}><path d="M6 16V11a6 6 0 0 1 12 0v5l2 2H4z" /><path d="M10 21h4" /></Stroke>
}

export function BackIcon(props: IconProps) {
  return <Stroke {...props}><path d="M15 5l-7 7 7 7" /></Stroke>
}

export function CloseIcon(props: IconProps) {
  return <Stroke {...props}><path d="M6 6l12 12M18 6L6 18" /></Stroke>
}

export function LockIcon(props: IconProps) {
  return <Stroke {...props}><rect x="5" y="11" width="14" height="10" rx="2" /><path d="M8 11V8a4 4 0 0 1 8 0v3" /></Stroke>
}

export function PlayIcon({ size = 16 }: IconProps) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
      <path d="M7 4l13 8-13 8z" />
    </svg>
  )
}

export function UsersIcon(props: IconProps) {
  return (
    <Stroke {...props}>
      <circle cx="9" cy="8" r="3.5" />
      <path d="M2.5 20c.8-3.5 3.4-5.5 6.5-5.5s5.7 2 6.5 5.5M16 4.5a3.5 3.5 0 0 1 0 7M18 14.8c1.8.7 3 2.5 3.5 5.2" />
    </Stroke>
  )
}

export function SearchIcon(props: IconProps) {
  return <Stroke {...props}><circle cx="11" cy="11" r="7" /><path d="M20 20l-4-4" /></Stroke>
}

/** The FitSync mark: two rings that overlap (ui-design canvas: style guide). */
export function LogoMark() {
  return (
    <svg width="26" height="16" viewBox="0 0 22 14" fill="none" stroke="currentColor" strokeWidth={1.6} aria-hidden="true">
      <circle cx="7" cy="7" r="6" />
      <circle cx="15" cy="7" r="6" />
    </svg>
  )
}

export function UserPlusIcon(props: IconProps) {
  return <Stroke {...props}><circle cx="10" cy="8" r="4" /><path d="M3 21c1-4 4-6 7-6M19 14v6M16 17h6" /></Stroke>
}

export function MailIcon(props: IconProps) {
  return <Stroke {...props}><rect x="3" y="5" width="18" height="14" rx="3" /><path d="M3 7l9 6 9-6" /></Stroke>
}

export function EyeIcon(props: IconProps) {
  return <Stroke {...props}><path d="M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12z" /><circle cx="12" cy="12" r="3" /></Stroke>
}

export function ArrowRightIcon(props: IconProps) {
  return <Stroke {...props}><path d="M5 12h14M13 6l6 6-6 6" /></Stroke>
}

export function UserIcon(props: IconProps) {
  return <Stroke {...props}><circle cx="12" cy="8" r="4" /><path d="M4 21c1-4 4-6 8-6s7 2 8 6" /></Stroke>
}

export function TrophyIcon(props: IconProps) {
  return <Stroke {...props}><path d="M8 21h8M12 17v4M7 4h10v5a5 5 0 0 1-10 0z" /><path d="M7 6H4a3 3 0 0 0 3 4M17 6h3a3 3 0 0 1-3 4" /></Stroke>
}

export function ArrowUpIcon(props: IconProps) {
  return <Stroke {...props}><path d="M12 19V5M5 12l7-7 7 7" /></Stroke>
}

export function FlagIcon(props: IconProps) {
  return <Stroke {...props}><path d="M5 21V4M5 4h11l-2 4 2 4H5" /></Stroke>
}

export function CalendarIcon(props: IconProps) {
  return <Stroke {...props}><rect x="4" y="5" width="16" height="16" rx="3" /><path d="M4 10h16M9 3v4M15 3v4" /></Stroke>
}

export function ChartIcon(props: IconProps) {
  return <Stroke {...props}><path d="M4 20V10M10 20V4M16 20v-7M22 20H2" /></Stroke>
}

export function ListIcon(props: IconProps) {
  return <Stroke {...props}><path d="M4 5h16M4 12h16M4 19h10" /></Stroke>
}

export function ShieldIcon(props: IconProps) {
  return <Stroke {...props}><path d="M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z" /></Stroke>
}

export function DownloadIcon(props: IconProps) {
  return <Stroke {...props}><path d="M12 3v12M7 10l5 5 5-5M5 21h14" /></Stroke>
}

export function DropIcon(props: IconProps) {
  return <Stroke {...props}><path d="M12 3c3 4 6 7 6 11a6 6 0 0 1-12 0c0-4 3-7 6-11z" /></Stroke>
}

export function DumbbellIcon(props: IconProps) {
  return <Stroke {...props}><path d="M6 7v10M18 7v10M3 10v4M21 10v4M6 12h12" /></Stroke>
}

export function PulseIcon(props: IconProps) {
  return <Stroke {...props}><path d="M3 12h4l3-7 4 14 3-7h4" /></Stroke>
}

export function ScaleIcon(props: IconProps) {
  return <Stroke {...props}><path d="M5 20h14l-2-12H7zM9 8a3 3 0 0 1 6 0" /></Stroke>
}

export function CameraIcon(props: IconProps) {
  return <Stroke {...props}><path d="M4 8h3l2-3h6l2 3h3v11H4z" /><circle cx="12" cy="13" r="3.5" /></Stroke>
}

export function ForkIcon(props: IconProps) {
  return <Stroke {...props}><path d="M7 3v7a2 2 0 0 0 4 0V3M9 12v9M17 3c-2 0-3 2-3 5s1 4 3 4v9" /></Stroke>
}

export function HistoryIcon(props: IconProps) {
  return <Stroke {...props}><path d="M3 12a9 9 0 1 0 3-6.7L3 8M3 3v5h5M12 7v5l3 2" /></Stroke>
}

export function TimerIcon(props: IconProps) {
  return <Stroke {...props}><circle cx="12" cy="13" r="8" /><path d="M12 9v4l2 2M9 2h6" /></Stroke>
}

export function UndoIcon(props: IconProps) {
  return <Stroke {...props}><path d="M9 14L4 9l5-5" /><path d="M4 9h10a6 6 0 0 1 0 12h-3" /></Stroke>
}

export function RedoIcon(props: IconProps) {
  return <Stroke {...props}><path d="M15 14l5-5-5-5" /><path d="M20 9H10a6 6 0 0 0 0 12h3" /></Stroke>
}

export function CheckIcon(props: IconProps) {
  return <Stroke {...props}><path d="M5 12l5 5 9-10" /></Stroke>
}

export function ChevronDownIcon(props: IconProps) {
  return <Stroke {...props}><path d="M6 9l6 6 6-6" /></Stroke>
}
