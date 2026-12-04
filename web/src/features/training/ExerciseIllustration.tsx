import type { ReactNode } from 'react'

/**
 * The default illustration of an exercise, drawn from its equipment. The design shows a picture per exercise and the
 * client's own machine photos; photos belong to the Media module, which is future work, so every exercise shows this
 * drawing instead (decision of 4 Dec 2026).
 */
export function ExerciseIllustration({ equipment, className = '' }: { equipment: string; className?: string }) {
  return (
    <svg viewBox="0 0 160 120" role="img" aria-label={`${label(equipment)} illustration`} className={className}
      fill="none" stroke="currentColor" strokeWidth="5" strokeLinecap="round" strokeLinejoin="round">
      {DRAWINGS[equipment] ?? DRAWINGS.BODYWEIGHT}
    </svg>
  )
}

function label(equipment: string): string {
  return equipment.charAt(0) + equipment.slice(1).toLowerCase()
}

const plate = (x: number, height: number) => <rect x={x} y={60 - height / 2} width="10" height={height} rx="3" />

const DRAWINGS: Record<string, ReactNode> = {
  BARBELL: (
    <g className="text-lime">
      <path d="M14 60h132" stroke="#fcfcfc" />
      {plate(28, 54)}{plate(42, 40)}{plate(108, 40)}{plate(122, 54)}
      <path d="M58 60h44" strokeWidth="7" />
    </g>
  ),
  DUMBBELL: (
    <g className="text-lime">
      <path d="M52 60h56" stroke="#fcfcfc" strokeWidth="7" />
      <rect x="30" y="34" width="20" height="52" rx="6" />
      <rect x="110" y="34" width="20" height="52" rx="6" />
      <path d="M22 46v28M138 46v28" />
    </g>
  ),
  MACHINE: (
    <g className="text-lime">
      <path d="M40 104V18h80v86M40 104h96" stroke="#fcfcfc" />
      <rect x="54" y="30" width="22" height="46" rx="5" />
      <path d="M65 76v14M88 62h22M110 50v24" />
      <rect x="84" y="80" width="30" height="10" rx="4" />
    </g>
  ),
  CABLE: (
    <g className="text-lime">
      <path d="M36 104V14h22v90M30 104h34" stroke="#fcfcfc" />
      <circle cx="58" cy="24" r="7" />
      <path d="M64 24l58 46" strokeWidth="3" />
      <path d="M114 70h18M123 64v12" />
      <rect x="40" y="62" width="14" height="30" rx="3" />
    </g>
  ),
  BODYWEIGHT: (
    <g className="text-lime">
      <circle cx="80" cy="26" r="11" />
      <path d="M80 37v36M80 48l-24 16M80 48l24 16M80 73l-18 32M80 73l18 32" stroke="#fcfcfc" />
    </g>
  ),
}
