import { portion, stepGrams, trim } from './macros'
import type { Macros } from './types'

interface PortionPickerProps {
  per100g: Macros
  grams: number
  onGrams: (grams: number) => void
  large?: boolean
}

/** The grams of a portion, ±10 g, and what that portion brings (FR-11); the kcal tile is the design's lime one. */
export function PortionPicker({ per100g, grams, onGrams, large }: PortionPickerProps) {
  const macros = portion(per100g, grams)
  return (
    <>
      <div className={`flex items-center justify-between rounded-full px-2.5 ${large ? 'h-[76px] bg-surface' : 'h-[72px] bg-ground'}`}>
        <button type="button" aria-label="Less" onClick={() => onGrams(stepGrams(grams, -1))}
          className="size-[52px] rounded-full bg-line text-[22px] text-chalk">−</button>
        <output aria-label="Grams" className="flex items-baseline gap-1.5">
          <b className="font-display text-4xl">{grams}</b><span className="text-[13px] text-muted">g</span>
        </output>
        <button type="button" aria-label="More" onClick={() => onGrams(stepGrams(grams, 1))}
          className="size-[52px] rounded-full bg-line text-[22px] text-chalk">+</button>
      </div>
      <div aria-label="Portion" role="group" className="grid grid-cols-4 gap-2">
        <Tile value={String(macros.kcal)} label="kcal" highlight />
        <Tile value={trim(macros.proteinG)} label="protein g" />
        <Tile value={trim(macros.carbsG)} label="carbs g" />
        <Tile value={trim(macros.fatG)} label="fat g" />
      </div>
    </>
  )
}

function Tile({ value, label, highlight }: { value: string; label: string; highlight?: boolean }) {
  return (
    <div className={`flex flex-col items-center gap-0.5 rounded-[20px] px-2 py-3 ${highlight ? 'bg-lime text-ground' : 'bg-surface'}`}>
      <b className="font-display text-xl">{value}</b>
      <span className={`text-[11px] ${highlight ? 'font-semibold' : 'text-muted'}`}>{label}</span>
    </div>
  )
}
