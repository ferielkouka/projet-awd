// Visuel abstrait noir/orange généré à partir de l'id de l'offre (pas d'image externe).
const PALETTES = [
  ['#FF5B14', '#1B1B1F', '#FF9A5C'],
  ['#E8430C', '#101014', '#FFB38A'],
  ['#FF7A3D', '#22160F', '#FFD2B8'],
  ['#F2551B', '#0D0D10', '#FF8A4C'],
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
