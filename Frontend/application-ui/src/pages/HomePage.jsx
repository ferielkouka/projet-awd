import { useMemo, useState } from 'react'
import { Search } from 'lucide-react'
import { applicationsApi, offersApi } from '../api/services'
import { useAsync } from '../api/useAsync'
import { useI18n } from '../i18n/I18nProvider'
import OfferCard from '../components/OfferCard'
import { EmptyState, ErrorState, Loader } from '../components/ui'

export default function HomePage() {
  const { t } = useI18n()
  const offers = useAsync(() => offersApi.list(), [])
  const mine = useAsync(() => applicationsApi.mine().catch(() => []), [])
  const [query, setQuery] = useState('')
  const [type, setType] = useState('ALL')

  const appliedIds = useMemo(() => new Set((mine.data || [])
    .filter((a) => a.statut !== 'WITHDRAWN').map((a) => a.offerId)), [mine.data])

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase()
    return (offers.data || []).filter((o) =>
      (type === 'ALL' || o.type === type) &&
      (!q || [o.title, o.domain, o.location, ...(o.requiredSkills || [])].join(' ').toLowerCase().includes(q)))
  }, [offers.data, query, type])

  return (
    <div className="page">
      <h1 className="hero-title">{t('home.title1')}<br /><b>{t('home.title2')}</b></h1>

      <div className="search-row">
        <label className="search">
          <Search size={18} />
          <input value={query} onChange={(e) => setQuery(e.target.value)} placeholder={t('home.search')} />
        </label>
      </div>
      <div className="segmented" role="tablist">
        {[['ALL', t('home.all')], ['INTERNSHIP', t('home.internship')], ['JOB', t('home.job')]].map(([k, label]) => (
          <button key={k} role="tab" aria-selected={type === k} className={type === k ? 'on' : ''} onClick={() => setType(k)}>{label}</button>
        ))}
      </div>

      <h2 className="section-title">{t('home.recommended')}</h2>
      {offers.loading ? <Loader /> : offers.error ? <ErrorState error={offers.error} onRetry={offers.reload} /> :
        filtered.length === 0 ? <EmptyState text={t('home.empty')} /> : (
          <div className="offer-grid">
            {filtered.map((o) => <OfferCard key={o.id} offer={o} applied={appliedIds.has(o.id)} />)}
          </div>
        )}
    </div>
  )
}
