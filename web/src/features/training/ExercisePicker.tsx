import { useState } from 'react'
import type { Exercise } from './types'

interface ExercisePickerProps {
  exercises: Exercise[]
  onPick: (exercise: Exercise) => void
  onClose: () => void
}

/** Choose a catalogue exercise to add (FR-04): type a few letters to narrow the list. */
export function ExercisePicker({ exercises, onPick, onClose }: ExercisePickerProps) {
  const [query, setQuery] = useState('')
  const shown = exercises.filter((exercise) => exercise.name.toLowerCase().includes(query.trim().toLowerCase()))

  return (
    <section className="flex flex-col gap-3 rounded-[28px] border border-line bg-surface p-5" aria-label="Add exercise">
      <div className="flex items-center gap-3">
        <input
          className="h-12 flex-1 rounded-full border border-line bg-surface-2 px-5 text-chalk outline-none focus:border-lime"
          placeholder="Search exercises"
          aria-label="Search exercises"
          autoFocus
          value={query}
          onChange={(e) => setQuery(e.target.value)}
        />
        <button type="button" className="text-sm text-muted" onClick={onClose}>
          Cancel
        </button>
      </div>
      <ul className="flex max-h-80 flex-col gap-1 overflow-y-auto">
        {shown.map((exercise) => (
          <li key={exercise.id}>
            <button
              type="button"
              className="flex h-14 w-full items-center justify-between rounded-2xl px-4 text-left hover:bg-surface-2"
              onClick={() => onPick(exercise)}
            >
              <span>{exercise.name}</span>
              <span className="text-xs text-muted lowercase">{exercise.muscleGroup}</span>
            </button>
          </li>
        ))}
        {shown.length === 0 && <li className="px-4 py-3 text-sm text-muted">No exercise matches “{query}”.</li>}
      </ul>
    </section>
  )
}
