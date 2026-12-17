import { useEffect, useMemo, useState } from 'react'
import { CalendarCheck, ChevronRight, Undo2 } from 'lucide-react'
import { Link } from 'react-router-dom'
import { applicationsApi, offersApi } from '../api/services'
import { useAsync } from '../api/useAsync'
import { useI18n } from '../i18n/I18nProvider'
import OfferArt from '../components/OfferArt'
import { EmptyState, ErrorState, Loader, Modal, StatusBadge, Timeline, useErrorText, useToast } from '../components/ui'

const ACTIVE = ['PENDING', 'UNDER_REVIEW']
const REASONS = ['FOUND_ANOTHER_OPPORTUNITY', 'OFFER_NO_LONGER_RELEVANT', 'OTHER']

export default function MyApplicationsPage() {
  const { t } = useI18n()
  const apps = useAsync(() => applicationsApi.mine(), [])
  const [offers, setOffers] = useState({})
  const [filter, setFilter] = useState('all')
  const [selected, setSelected] = useState(null)

  // titres des offres (offer-service) pour un affichage lisible
  useEffect(() => {
    const ids = [...new Set((apps.data || []).map((a) => a.offerId))].filter((id) => !(id in offers))
    ids.forEach((id) => offersApi.get(id).then((o) => setOffers((m) => ({ ...m, [id]: o })), () => setOffers((m) => ({ ...m, [id]: null }))))
  }, [apps.data]) // eslint-disable-line react-hooks/exhaustive-deps

  const list = useMemo(() => (apps.data || []).filter((a) =>
    filter === 'all' || (filter === 'active' ? ACTIVE.includes(a.statut) : !ACTIVE.includes(a.statut))), [apps.data, filter])

  return (
    <div className="page">
      <h1 className="page-title">{t('apps.title')}</h1>
      <div className="segmented">
        {['all', 'active', 'done'].map((k) => (
          <button key={k} className={filter === k ? 'on' : ''} onClick={() => setFilter(k)}>{t(`apps.filters.${k}`)}</button>
        ))}
      </div>

      {apps.loading ? <Loader /> : apps.error ? <ErrorState error={apps.error} onRetry={apps.reload} /> :
        list.length === 0 ? <EmptyState text={t('apps.empty')} action={<Link className="btn btn-primary" to="/">{t('apps.explore')}</Link>} /> : (
          <ul className="app-list">
            {list.map((a) => (
              <li key={a.id}>
                <button className="app-row" onClick={() => setSelected(a)}>
                  <div className="app-thumb"><OfferArt offer={offers[a.offerId] || { id: a.offerId, title: `#${a.offerId}` }} /></div>
                  <div className="app-main">
                    <strong>{offers[a.offerId]?.title || `${t('apps.offer')} #${a.offerId}`}</strong>
                    <span className="muted small">{offers[a.offerId]?.location}</span>
                    <StatusBadge status={a.statut} />
                  </div>
                  <ChevronRight size={20} className="muted" />
                </button>
              </li>
            ))}
          </ul>
        )}

      {selected && (
        <ApplicationDetail app={selected} offer={offers[selected.offerId]} onClose={() => setSelected(null)}
                           onChanged={() => { setSelected(null); apps.reload() }} />
      )}
    </div>
  )
}

function ApplicationDetail({ app, offer, onClose, onChanged }) {
  const { t, formatDate } = useI18n()
  const toast = useToast()
  const errorText = useErrorText()
  const history = useAsync(() => applicationsApi.history(app.id), [app.id])
  const [confirm, setConfirm] = useState(false)
  const [reason, setReason] = useState(REASONS[0])
  const [error, setError] = useState(null)

  const withdraw = async () => {
    try {
      await applicationsApi.withdraw(app.id, reason)
      toast(t('apps.withdrawn'))
      onChanged()
    } catch (e) { setError(e) }
  }

  return (
    <Modal title={offer?.title || `${t('apps.offer')} #${app.offerId}`} onClose={onClose}>
      <div className="detail-top">
        <StatusBadge status={app.statut} />
        <span className="muted small">{t('apps.appliedOn')} {formatDate(app.dateCandidature, true)}</span>
      </div>
      {app.dateEntretien && (
        <div className="interview"><CalendarCheck size={18} /> {t('apps.interview')} {formatDate(app.dateEntretien, true)}</div>
      )}
      {app.lettreMotivation && (<><h4>{t('apps.letter')}</h4><p className="letter">{app.lettreMotivation}</p></>)}
      <h4>{t('apps.history')}</h4>
      {history.loading ? <Loader /> : history.error ? <ErrorState error={history.error} /> : <Timeline items={history.data} />}
      {error && <div className="alert">{errorText(error)}</div>}

      {ACTIVE.includes(app.statut) && !confirm && (
        <button className="btn btn-danger block" onClick={() => setConfirm(true)}><Undo2 size={16} />{t('apps.withdraw')}</button>
      )}
      {confirm && (
        <div className="confirm">
          <strong>{t('apps.withdrawTitle')}</strong>
          <span className="muted small">{t('apps.withdrawHint')}</span>
          <label className="field">
            <span>{t('apps.reason')}</span>
            <select value={reason} onChange={(e) => setReason(e.target.value)}>
              {REASONS.map((r) => <option key={r} value={r}>{t(`reasons.${r}`)}</option>)}
            </select>
          </label>
          <div className="form-actions">
            <button className="btn btn-ghost" onClick={() => setConfirm(false)}>{t('apply.cancel')}</button>
            <button className="btn btn-danger" onClick={withdraw}>{t('apps.confirmWithdraw')}</button>
          </div>
        </div>
      )}
    </Modal>
  )
}
