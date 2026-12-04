import { Link } from 'react-router'
import { useTemplates } from './plansApi'

/** The coach's templates under the navigation (ui-design canvas: PlanBuilder), the open one marked. */
export function TemplatesSidebar({ openId }: { openId: string | null }) {
  const templates = useTemplates()
  return (
    <section aria-label="Templates" className="mt-5 flex flex-col gap-1.5">
      <span className="px-2 text-[11px] tracking-[0.08em] text-muted uppercase">Templates</span>
      {(templates.data ?? []).map((template) => (
        <Link key={template.id} to={`/coach/templates?id=${template.id}`} aria-current={template.id === openId ? 'true' : undefined}
          className={`flex h-10 items-center justify-between rounded-full px-3.5 text-[13px] ${
            template.id === openId ? 'bg-[#1e1f23] text-chalk' : 'text-[#d4d4ce]'}`}>
          <span className="truncate">{template.name}</span>
          <span className="shrink-0 pl-2 whitespace-nowrap text-muted">{template.weeks} w</span>
        </Link>
      ))}
      <Link to="/coach/templates/new" className="flex h-10 items-center rounded-full px-3.5 text-[13px] text-lime">+ New template</Link>
    </section>
  )
}
