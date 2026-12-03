interface StepperProps {
  label: string
  value: string
  onDecrease: () => void
  onIncrease: () => void
  disabled?: boolean
}

/** A big value with − and + buttons (ui-design: value picker), 48 px targets for one-handed use at the gym. */
export function Stepper({ label, value, onDecrease, onIncrease, disabled }: StepperProps) {
  return (
    <div className="flex flex-1 flex-col items-center gap-1">
      <span className="text-[11px] font-semibold tracking-[0.08em] text-muted uppercase">{label}</span>
      <div className="flex items-center gap-2">
        <button
          type="button"
          className="size-12 rounded-full bg-surface-2 text-2xl text-chalk disabled:opacity-40"
          aria-label={`Less ${label.toLowerCase()}`}
          onClick={onDecrease}
          disabled={disabled}
        >
          −
        </button>
        <output className="font-display min-w-20 text-center text-2xl font-bold tabular-nums" aria-label={label}>
          {value}
        </output>
        <button
          type="button"
          className="size-12 rounded-full bg-surface-2 text-2xl text-chalk disabled:opacity-40"
          aria-label={`More ${label.toLowerCase()}`}
          onClick={onIncrease}
          disabled={disabled}
        >
          +
        </button>
      </div>
    </div>
  )
}
