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
