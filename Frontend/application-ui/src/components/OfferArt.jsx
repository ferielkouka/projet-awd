// Visuel abstrait bleu marine / ardoise généré à partir de l'id de l'offre (pas d'image externe).
const PALETTES = [
  ['#2563EB', '#0F172A', '#60A5FA'],
  ['#1D4ED8', '#111827', '#93C5FD'],
  ['#0EA5E9', '#0F172A', '#7DD3FC'],
  ['#4F46E5', '#1E1B4B', '#A5B4FC'],
]

export function initials(text = '') {
  return text.split(/\s+/).filter(Boolean).slice(0, 2).map((w) => w[0]).join('').toUpperCase()
}

export default function OfferArt({ offer, tall = false }) {
  const [a, b, c] = PALETTES[(offer?.id ?? 0) % PALETTES.length]
  const style = {
    background: `radial-gradient(120% 90% at 85% 10%, ${a} 0%, transparent 55%),
      radial-gradient(90% 80% at 10% 100%, ${c}55 0%, transparent 60%),
      linear-gradient(135deg, ${b} 0%, #000 100%)`,
  }
  return (
    <div className={`offer-art ${tall ? 'offer-art-tall' : ''}`} style={style} aria-hidden="true">
      <div className="offer-art-wave" />
      <span className="offer-art-mark">{initials(offer?.title)}</span>
    </div>
  )
}
