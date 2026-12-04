import type { ReactNode } from 'react'
import { BottomNav } from './BottomNav'

/**
 * The frame of every client page, as in the design (mobile-first, NFR-05): one 390 px column on the dark ground,
 * a soft green glow at the top, and the floating navigation at the bottom. Each page brings its own header. A
 * full-screen task such as logging a weight leaves the navigation out (`nav={false}`), as the design does.
 */
export function ClientLayout({ children, nav = true }: { children: ReactNode; nav?: boolean }) {
  return (
    <main className={`relative mx-auto flex min-h-dvh max-w-[390px] flex-col gap-3.5 px-4 pt-6 ${nav ? 'pb-28' : 'pb-6'}`}>
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-x-0 top-0 h-[260px] bg-[radial-gradient(90%_100%_at_30%_0%,#233010_0%,#0f1012_70%)]"
      />
      <div className="relative flex flex-1 flex-col gap-3.5">{children}</div>
      {nav && <BottomNav />}
    </main>
  )
}
