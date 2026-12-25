import { useMemo, useState } from 'react'
import { ArrowLeft, Bookmark, BookmarkCheck, CalendarClock, CheckCircle2, MapPin } from 'lucide-react'
import { useNavigate, useParams } from 'react-router-dom'
import { applicationsApi, offersApi } from '../api/services'
import { useAsync } from '../api/useAsync'
import { useAuth } from '../auth/AuthProvider'
import { useI18n } from '../i18n/I18nProvider'
import OfferArt from '../components/OfferArt'
import { formatSalary } from '../components/OfferCard'
import { useSaved } from '../components/useSaved'
import { Accordion, ErrorState, Loader } from '../components/ui'
import ApplyModal from './ApplyModal'
import AiMatchCard from './AiMatchCard'

export default function OfferDetailsPage() {
  const { id } = useParams()
  const navigate = useNavigate()
  const { t, formatDate } = useI18n()
  const { isStudent } = useAuth()
  const { isSaved, toggle } = useSaved()
  const offer = useAsync(() => offersApi.get(id), [id])
  const mine = useAsync(() => (isStudent ? applicationsApi.mine() : Promise.resolve([])).catch(() => []), [isStudent])
  const [applying, setApplying] = useState(false)

  const existing = useMemo(() => (mine.data || [])
    .find((a) => String(a.offerId) === String(id) && a.statut !== 'WITHDRAWN'), [mine.data, id])

  if (offer.loading) return <div className="page"><Loader /></div>
  if (offer.error) return <div className="page"><ErrorState error={offer.error} onRetry={offer.reload} /></div>
  const o = offer.data
  const open = o.status === 'ACTIVE' && (!o.deadline || new Date(o.deadline) >= new Date(new Date().toDateString()))

  return (
    <div className="page details">
      <div className="details-head">
        <button className="icon-btn round" onClick={() => navigate(-1)} aria-label={t('common.back')}><ArrowLeft size={20} /></button>
        <h2>{t('offer.details')}</h2>
        <button className="icon-btn round" onClick={() => toggle(o.id)} aria-label={t('common.bookmark')}>
          {isSaved(o.id) ? <BookmarkCheck size={20} /> : <Bookmark size={20} />}
        </button>
      </div>

      <div className="details-grid">
        <div>
          <OfferArt offer={o} tall />
          <h1 className="details-title">{o.title}</h1>
          <div className="meta">
            <span>{t(`types.${o.type}`)}</span><i />
            <span><MapPin size={14} /> {o.location}</span><i />
            <span>{o.domain}</span>
          </div>
          {formatSalary(o.salary, t) && <p className="salary">{formatSalary(o.salary, t)}</p>}
        </div>

        <div className="details-side">
          <Accordion title={t('offer.about')} defaultOpen><p>{o.description}</p></Accordion>
          <Accordion title={t('offer.skills')}>
            <div className="chips">{(o.requiredSkills || []).map((s) => <span key={s} className="chip chip-soft">{s}</span>)}</div>
          </Accordion>
          <Accordion title={t('offer.requirements')}>
            <p><b>{t('offer.education')} :</b> {o.educationLevel || '—'}</p>
            <p><b>{t('offer.domain')} :</b> {o.domain || '—'}</p>
          </Accordion>
          <Accordion title={t('offer.info')}>
            <p><CalendarClock size={14} /> <b>{t('offer.deadline')} :</b> {o.deadline ? formatDate(o.deadline) : t('offer.noDeadline')}</p>
            <p><b>{t('offer.published')} :</b> {formatDate(o.publicationDate)}</p>
          </Accordion>

          {isStudent && <AiMatchCard offerId={o.id} />}

          {isStudent && (existing ? (
            <button className="btn btn-success btn-lg block" onClick={() => navigate('/applications')}>
              <CheckCircle2 size={18} />{t('offer.alreadyApplied')}
            </button>
          ) : (
            <button className="btn btn-primary btn-lg block" disabled={!open} onClick={() => setApplying(true)}>
              {open ? t('offer.apply') : t('offer.closed')}
            </button>
          ))}
        </div>
      </div>

      {applying && (
        <ApplyModal offer={o} onClose={() => setApplying(false)}
                    onDone={() => { setApplying(false); navigate('/applications') }} />
      )}
    </div>
  )
}
