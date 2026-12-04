/**
 * The default picture of a food or recipe: a bowl. The design shows a photo per food and the client's own food
 * photos; photos belong to the Media module, which is future work (decision of 4 Dec 2026).
 */
export function FoodIllustration({ recipe = false, className = '' }: { recipe?: boolean; className?: string }) {
  return (
    <svg viewBox="0 0 160 120" role="img" aria-label={recipe ? 'Recipe illustration' : 'Food illustration'}
      className={className} fill="none" strokeLinecap="round" strokeLinejoin="round">
      <path d="M22 62h116c0 28-26 44-58 44S22 90 22 62z" stroke="#fcfcfc" strokeWidth="5" />
      <path d="M60 106h40" stroke="#fcfcfc" strokeWidth="5" />
      {recipe ? (
        <g stroke="#b2ee37" strokeWidth="5">
          <circle cx="58" cy="50" r="10" /><circle cx="82" cy="44" r="12" /><circle cx="104" cy="52" r="9" />
          <path d="M112 18l-18 30M124 24l-24 28" stroke="#fcfcfc" strokeWidth="4" />
        </g>
      ) : (
        <g stroke="#b2ee37" strokeWidth="5">
          <path d="M50 54c6-16 22-24 34-20s22 14 26 20" />
          <path d="M70 40c2-10 8-16 14-18M90 44c4-8 10-12 16-12" />
        </g>
      )}
    </svg>
  )
}
