import { useEffect, useMemo, useState } from 'react'
import { ArrowLeft, CalendarPlus, Check, Eye, FileText, MessageSquarePlus, Users, X } from 'lucide-react'
import { applicationsApi, offersApi } from '../api/services'
import { useAsync } from '../api/useAsync'
import { useAuth } from '../auth/AuthProvider'
import { useI18n } from '../i18n/I18nProvider'
import OfferArt from '../components/OfferArt'
import { EmptyState, ErrorState, Loader, Modal, StatusBadge, useErrorText, useToast } from '../components/ui'
import PlanInterviewModal from './PlanInterviewModal'
import AiCandidates from './AiCandidates'

export default function RecruiterPage() {
  const { user } = useAuth()
  const { t } = useI18n()
  const [companyId, setCompanyId] = useState(user.companyId || '')
  const [draft, setDraft] = useState(user.companyId || '')
  const [offer, setOffer] = useState(null)

  return (
    <div className="page">
      <h1 className="page-title">{t('recruiter.title')}</h1>
      {!user.companyId && (
        <form className="company-form" onSubmit={(e) => { e.preventDefault(); setCompanyId(draft.trim()); setOffer(null) }}>
          <span className="muted small">{t('recruiter.companyMissing')}</span>
          <div className="demo-row">
            <input className="input" value={draft} onChange={(e) => setDraft(e.target.value)} placeholder={t('recruiter.company')} />
            <button className="btn btn-primary">{t('recruiter.load')}</button>
          </div>
        </form>
      )}
      {companyId && (offer
        ? <OfferApplications offer={offer} onBack={() => setOffer(null)} />
        : <><CompanyOffers companyId={companyId} onOpen={setOffer} /><AiCandidates companyId={companyId} /></>)}
    </div>
  )
}

function CompanyOffers({ companyId, onOpen }) {
  const { t } = useI18n()
  const offers = useAsync(() => offersApi.byCompany(companyId), [companyId])
  if (offers.loading) return <Loader />
  if (offers.error) return <ErrorState error={offers.error} onRetry={offers.reload} />
  if (!offers.data.length) return <EmptyState text={t('recruiter.noOffers')} />
  return (
    <>
      <h2 className="section-title">{t('recruiter.myOffers')} · {t('recruiter.company')} #{companyId}</h2>
      <ul className="app-list">
        {offers.data.map((o) => (
          <li key={o.id}>
            <button className="app-row" onClick={() => onOpen(o)}>
              <div className="app-thumb"><OfferArt offer={o} /></div>
              <div className="app-main">
                <strong>{o.title}</strong>
                <span className="muted small">{o.location} · {t(`types.${o.type}`)}</span>
                <span className={`badge ${o.status === 'ACTIVE' ? 'badge-UNDER_REVIEW' : 'badge-WITHDRAWN'}`}>{o.status}</span>
              </div>
              <Users size={20} className="muted" />
            </button>
          </li>
        ))}
      </ul>
    </>
  )
}

function OfferApplications({ offer, onBack }) {
  const { t, formatDate } = useI18n()
  const toast = useToast()
  const errorText = useErrorText()
  const apps = useAsync(() => applicationsApi.byOffer(offer.id), [offer.id])
  const [notesFor, setNotesFor] = useState(null)
  const [planFor, setPlanFor] = useState(null)

  const stats = useMemo(() => {
    const l = apps.data || []
    return { total: l.length, pending: l.filter((a) => ['PENDING', 'UNDER_REVIEW'].includes(a.statut)).length, accepted: l.filter((a) => a.statut === 'ACCEPTED').length }
  }, [apps.data])

  const change = async (a, statut) => {
    try {
      const updated = await applicationsApi.updateStatus(a.id, statut)
      apps.setData((list) => list.map((x) => (x.id === a.id ? updated : x)))
      toast(t('recruiter.statusUpdated'))
    } catch (e) { toast(errorText(e), 'error') }
  }

  return (
    <>
      <button className="link-back" onClick={onBack}><ArrowLeft size={16} />{t('recruiter.back')}</button>
      <h2 className="section-title">{offer.title}</h2>
      <div className="stats">
        <div><b>{stats.total}</b><span>{t('recruiter.stats.total')}</span></div>
        <div><b>{stats.pending}</b><span>{t('recruiter.stats.pending')}</span></div>
        <div><b>{stats.accepted}</b><span>{t('recruiter.stats.accepted')}</span></div>
      </div>
      {apps.loading ? <Loader /> : apps.error ? <ErrorState error={apps.error} onRetry={apps.reload} /> :
        apps.data.length === 0 ? <EmptyState text={t('recruiter.none')} /> : (
          <ul className="cand-list">
            {apps.data.map((a) => (
              <li key={a.id} className="cand">
                <div className="cand-head">
                  <div>
                    <strong>{t('recruiter.student')} {a.studentId}</strong>
                    <span className="muted small"><FileText size={13} /> {t('recruiter.cv')} #{a.cvId} · {formatDate(a.dateCandidature, true)}</span>
                  </div>
                  <StatusBadge status={a.statut} />
                </div>
                {a.lettreMotivation && <p className="letter">{a.lettreMotivation}</p>}
                <div className="cand-actions">
                  {a.statut === 'PENDING' && <button className="btn btn-white sm" onClick={() => change(a, 'UNDER_REVIEW')}><Eye size={15} />{t('recruiter.review')}</button>}
                  {a.statut === 'UNDER_REVIEW' && <>
                    <button className="btn btn-success sm" onClick={() => change(a, 'ACCEPTED')}><Check size={15} />{t('recruiter.accept')}</button>
                    <button className="btn btn-danger sm" onClick={() => change(a, 'REJECTED')}><X size={15} />{t('recruiter.reject')}</button>
                  </>}
                  {a.statut === 'ACCEPTED' && (
                    <button className="btn btn-primary sm" onClick={() => setPlanFor(a)}><CalendarPlus size={15} />{t('interviews.plan')}</button>
                  )}
                  <button className="btn btn-ghost sm" onClick={() => setNotesFor(a)}><MessageSquarePlus size={15} />{t('recruiter.notes')}</button>
                </div>
              </li>
            ))}
          </ul>
        )}
      {notesFor && <NotesModal app={notesFor} onClose={() => setNotesFor(null)} />}
      {planFor && <PlanInterviewModal app={planFor} onClose={() => setPlanFor(null)} />}
    </>
  )
}

function NotesModal({ app, onClose }) {
  const { t, formatDate } = useI18n()
  const toast = useToast()
  const errorText = useErrorText()
  const notes = useAsync(() => applicationsApi.notes(app.id), [app.id])
  const [text, setText] = useState('')
  const [error, setError] = useState(null)

  useEffect(() => setError(null), [text])

  const add = async (e) => {
    e.preventDefault()
    try {
      const n = await applicationsApi.addNote(app.id, text.trim())
      notes.setData((l) => [n, ...(l || [])])
      setText('')
      toast(t('recruiter.noteAdded'))
    } catch (err) { setError(err) }
  }

  return (
    <Modal title={`${t('recruiter.notes')} · ${t('recruiter.student')} ${app.studentId}`} onClose={onClose}>
      <p className="muted small">{t('recruiter.notesHint')}</p>
      <form onSubmit={add} className="note-form">
        <textarea rows={3} value={text} maxLength={2000} onChange={(e) => setText(e.target.value)} placeholder={t('recruiter.notePh')} />
        <button className="btn btn-primary" disabled={!text.trim()}>{t('recruiter.addNote')}</button>
      </form>
      {error && <div className="alert">{errorText(error)}</div>}
      {notes.loading ? <Loader /> : notes.error ? <ErrorState error={notes.error} /> : (
        <ul className="notes">
          {notes.data.map((n) => (
            <li key={n.id}><p>{n.contenu}</p><span className="muted small">{n.auteurId} · {formatDate(n.dateCreation, true)}</span></li>
          ))}
        </ul>
      )}
    </Modal>
  )
}
