import { useEffect, useState } from 'react'
import { offersApi } from '../api/services'
import { useI18n } from '../i18n/I18nProvider'
import OfferCard from '../components/OfferCard'
import { useSaved } from '../components/useSaved'
import { EmptyState, Loader } from '../components/ui'

export default function SavedPage() {
  const { t } = useI18n()
  const { ids } = useSaved()
  const [offers, setOffers] = useState(null)

  useEffect(() => {
    Promise.all(ids.map((id) => offersApi.get(id).catch(() => null)))
      .then((list) => setOffers(list.filter(Boolean)))
  }, [ids.join(',')]) // eslint-disable-line react-hooks/exhaustive-deps

  return (
    <div className="page">
      <h1 className="page-title">{t('saved.title')}</h1>
      {offers === null ? <Loader /> : offers.length === 0 ? <EmptyState text={t('saved.empty')} /> : (
        <div className="offer-grid">{offers.map((o) => <OfferCard key={o.id} offer={o} />)}</div>
      )}
    </div>
  )
}
