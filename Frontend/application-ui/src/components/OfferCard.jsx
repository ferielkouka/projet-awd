import { Bookmark, BookmarkCheck, MapPin } from 'lucide-react'
import { Link } from 'react-router-dom'
import { useI18n } from '../i18n/I18nProvider'
import OfferArt from './OfferArt'
import { useSaved } from './useSaved'

export function formatSalary(salary, t) {
  if (salary == null) return null
  return `${Number(salary).toLocaleString()} TND ${t('offer.salary')}`
}

export default function OfferCard({ offer, applied }) {
  const { t } = useI18n()
  const { isSaved, toggle } = useSaved()
  const saved = isSaved(offer.id)
  return (
    <article className="offer-card">
      <Link to={`/offers/${offer.id}`} className="offer-card-link" aria-label={offer.title}>
        <OfferArt offer={offer} />
        <span className="chip chip-orange offer-chip">{t(`types.${offer.type}`) || offer.type}</span>
        <div className="offer-card-info">
          <div>
            <h3>{offer.title}</h3>
            <span className="offer-card-loc"><MapPin size={14} />{offer.location || offer.domain}</span>
          </div>
          <div className="offer-card-right">
            {applied && <span className="chip chip-light">{t('home.applied')}</span>}
            {formatSalary(offer.salary, t) && <strong>{formatSalary(offer.salary, t)}</strong>}
          </div>
        </div>
      </Link>
      <button className={`bookmark ${saved ? 'on' : ''}`} onClick={() => toggle(offer.id)}
              aria-pressed={saved} aria-label={t('common.bookmark')}>
        {saved ? <BookmarkCheck size={18} /> : <Bookmark size={18} />}
      </button>
    </article>
  )
}
