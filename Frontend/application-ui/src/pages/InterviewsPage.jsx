import { useMemo, useState } from 'react'
import { Ban, CalendarCheck, Check, MapPin, MessageSquareText, Star, Trash2, Video } from 'lucide-react'
import { interviewsApi } from '../api/services'
import { useAsync } from '../api/useAsync'
import { useAuth } from '../auth/AuthProvider'
import { useI18n } from '../i18n/I18nProvider'
import { EmptyState, ErrorState, Loader, Modal, StatusBadge, useErrorText, useToast } from '../components/ui'

const FILTERS = ['all', 'PLANIFIE', 'REALISE', 'ANNULE']

/**
 * Page "Entretiens" (interview-service) :
 * - étudiant  : GET /api/interviews/student/{son id} -> ses entretiens + le feedback reçu
 * - recruteur : GET /api/interviews (filtré sur son entreprise) -> réaliser / annuler / supprimer / feedback
 */
export default function InterviewsPage() {
  const { user, isRecruiter } = useAuth()
  const { t } = useI18n()
  const [filter, setFilter] = useState('all')
  const list = useAsync(
    () => (isRecruiter ? interviewsApi.all() : interviewsApi.byStudent(user.id)),
    [isRecruiter, user.id],
  )

  const shown = useMemo(() => {
    let l = list.data || []
    // un recruteur ne voit que les entretiens de son entreprise (si son compte en indique une)
    if (isRecruiter && user.companyId) l = l.filter((i) => i.companyId == null || String(i.companyId) === user.companyId)
    if (filter !== 'all') l = l.filter((i) => i.statut === filter)
    return [...l].sort((a, b) => new Date(a.dateHeure) - new Date(b.dateHeure))
  }, [list.data, filter, isRecruiter, user.companyId])

  const replace = (updated) => list.setData((l) => l.map((x) => (x.id === updated.id ? updated : x)))
  const drop = (id) => list.setData((l) => l.filter((x) => x.id !== id))

  return (
    <div className="page">
      <h1 className="page-title">{isRecruiter ? t('interviews.title') : t('interviews.mine')}</h1>
      <div className="segmented">
        {FILTERS.map((k) => (
          <button key={k} className={filter === k ? 'on' : ''} onClick={() => setFilter(k)}>{t(`interviews.filters.${k}`)}</button>
        ))}
      </div>
      {list.loading ? <Loader /> : list.error ? <ErrorState error={list.error} onRetry={list.reload} /> :
        shown.length === 0 ? <EmptyState text={t('interviews.empty')} /> : (
          <ul className="cand-list">
            {shown.map((i) => (
              <InterviewCard key={i.id} interview={i} canManage={isRecruiter} onUpdated={replace} onRemoved={drop} />
            ))}
          </ul>
        )}
    </div>
  )
}

function InterviewCard({ interview: i, canManage, onUpdated, onRemoved }) {
  const { t, formatDate } = useI18n()
  const toast = useToast()
  const errorText = useErrorText()
  const [feedbackOpen, setFeedbackOpen] = useState(false)

  const changeStatus = async (statut) => {
    try {
      onUpdated(await interviewsApi.changeStatus(i.id, statut))
      toast(t('interviews.statusUpdated'))
    } catch (e) { toast(errorText(e), 'error') }
  }

  const remove = async () => {
    try {
      await interviewsApi.remove(i.id)
      onRemoved(i.id)
      toast(t('interviews.removed'))
    } catch (e) { toast(errorText(e), 'error') }
  }

  return (
    <li className="cand">
      <div className="cand-head">
        <div>
          <strong><CalendarCheck size={16} /> {formatDate(i.dateHeure, true)}</strong>
          <span className="muted small">
            {t('interviews.application')} #{i.applicationId} · {t('recruiter.student')} {i.studentId}
            {i.companyId != null && ` · ${t('recruiter.company')} #${i.companyId}`}
          </span>
        </div>
        <StatusBadge status={i.statut} />
      </div>
      <div className="itv-info">
        {i.type === 'PRESENTIEL'
          ? <span><MapPin size={15} /> {t('interviews.types.PRESENTIEL')} · {i.lieu}</span>
          : <span><Video size={15} /> {t('interviews.types.EN_LIGNE')} · {i.lienVisio && (
              /^https?:\/\//.test(i.lienVisio)
                ? <a href={i.lienVisio} target="_blank" rel="noreferrer">{t('interviews.join')}</a>
                : i.lienVisio)}
            </span>}
      </div>
      <div className="cand-actions">
        {canManage && i.statut === 'PLANIFIE' && <>
          <button className="btn btn-success sm" onClick={() => changeStatus('REALISE')}><Check size={15} />{t('interviews.done')}</button>
          <button className="btn btn-white sm" onClick={() => changeStatus('ANNULE')}><Ban size={15} />{t('interviews.cancel')}</button>
        </>}
        {i.statut === 'REALISE' && (
          <button className="btn btn-ghost sm" onClick={() => setFeedbackOpen(true)}>
            <MessageSquareText size={15} />{canManage ? t('interviews.feedback') : t('interviews.seeFeedback')}
          </button>
        )}
        {canManage && i.statut !== 'REALISE' && (
          <button className="btn btn-danger sm" onClick={remove}><Trash2 size={15} />{t('interviews.remove')}</button>
        )}
      </div>
      {feedbackOpen && <FeedbackModal interview={i} canWrite={canManage} onClose={() => setFeedbackOpen(false)} />}
    </li>
  )
}

function Stars({ value }) {
  return (
    <span className="stars" aria-label={`${value}/5`}>
      {[1, 2, 3, 4, 5].map((n) => <Star key={n} size={16} fill={n <= value ? 'currentColor' : 'none'} />)}
    </span>
  )
}

/** GET /api/interviews/{id}/feedback (404 = pas encore de feedback) ; POST pour le créer (un seul par entretien). */
function FeedbackModal({ interview, canWrite, onClose }) {
  const { t, formatDate } = useI18n()
  const toast = useToast()
  const errorText = useErrorText()
  const fb = useAsync(() => interviewsApi.feedback(interview.id).catch((e) => {
    if (e.status === 404) return null
    throw e
  }), [interview.id])
  const [form, setForm] = useState({ note: 4, commentaire: '', decision: 'RETENU' })
  const [sending, setSending] = useState(false)
  const [error, setError] = useState(null)

  const submit = async (e) => {
    e.preventDefault()
    setSending(true); setError(null)
    try {
      const saved = await interviewsApi.addFeedback(interview.id, {
        note: Number(form.note), commentaire: form.commentaire.trim() || null, decision: form.decision,
      })
      fb.setData(saved)
      toast(t('interviews.feedbackSaved'))
    } catch (err) { setError(err) } finally { setSending(false) }
  }

  return (
    <Modal title={`${t('interviews.feedback')} · ${formatDate(interview.dateHeure, true)}`} onClose={onClose}>
      {fb.loading ? <Loader /> : fb.error ? <ErrorState error={fb.error} onRetry={fb.reload} /> : fb.data ? (
        <div className="feedback-box">
          <Stars value={fb.data.note} />
          <strong>{t(`interviews.decisions.${fb.data.decision}`)}</strong>
          {fb.data.commentaire && <p className="letter">{fb.data.commentaire}</p>}
          <span className="muted small">{formatDate(fb.data.dateCreation, true)}</span>
        </div>
      ) : !canWrite ? <p className="muted">{t('interviews.noFeedback')}</p> : (
        <form onSubmit={submit} className="form">
          <label className="field">
            <span>{t('interviews.note')} : {form.note}</span>
            <input type="range" min="1" max="5" step="1" value={form.note}
                   onChange={(e) => setForm((f) => ({ ...f, note: e.target.value }))} />
          </label>
          <fieldset className="field">
            <span>{t('interviews.decision')}</span>
            <div className="choice-row">
              {['RETENU', 'NON_RETENU'].map((d) => (
                <button type="button" key={d} className={`btn btn-ghost sm ${form.decision === d ? 'on' : ''}`}
                        onClick={() => setForm((f) => ({ ...f, decision: d }))}>{t(`interviews.decisions.${d}`)}</button>
              ))}
            </div>
          </fieldset>
          <label className="field">
            <span>{t('interviews.comment')}</span>
            <textarea rows={4} maxLength={1000} value={form.commentaire} placeholder={t('interviews.commentPh')}
                      onChange={(e) => setForm((f) => ({ ...f, commentaire: e.target.value }))} />
          </label>
          {error && <div className="alert">{errorText(error)}</div>}
          <div className="form-actions">
            <button type="button" className="btn btn-ghost" onClick={onClose}>{t('apply.cancel')}</button>
            <button className="btn btn-primary" disabled={sending}>{t('interviews.sendFeedback')}</button>
          </div>
        </form>
      )}
    </Modal>
  )
}
