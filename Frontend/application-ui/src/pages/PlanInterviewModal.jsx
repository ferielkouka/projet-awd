import { useState } from 'react'
import { CalendarPlus } from 'lucide-react'
import { interviewsApi } from '../api/services'
import { useAsync } from '../api/useAsync'
import { useI18n } from '../i18n/I18nProvider'
import { Modal, StatusBadge, useErrorText, useToast } from '../components/ui'

const TYPES = ['PRESENTIEL', 'EN_LIGNE']

// Date minimale du champ datetime-local : maintenant + 1 h (le backend exige une date future)
function minDate() {
  const d = new Date(Date.now() + 60 * 60 * 1000)
  d.setMinutes(d.getMinutes() - d.getTimezoneOffset())
  return d.toISOString().slice(0, 16)
}

/**
 * Planifier un entretien pour une candidature ACCEPTED (POST /api/interviews).
 * interview-service vérifie lui-même la candidature auprès d'application-service (OpenFeign)
 * et reprend studentId / companyId de la candidature.
 */
export default function PlanInterviewModal({ app, onClose, onDone }) {
  const { t, formatDate } = useI18n()
  const toast = useToast()
  const errorText = useErrorText()
  const existing = useAsync(() => interviewsApi.byApplication(app.id), [app.id])
  const [form, setForm] = useState({ dateHeure: '', type: 'PRESENTIEL', lieu: '', lienVisio: '' })
  const [sending, setSending] = useState(false)
  const [error, setError] = useState(null)
  const set = (k) => (e) => setForm((f) => ({ ...f, [k]: e.target.value }))

  const submit = async (e) => {
    e.preventDefault()
    setSending(true); setError(null)
    try {
      await interviewsApi.create({
        applicationId: app.id,
        studentId: app.studentId != null ? String(app.studentId) : null,
        dateHeure: form.dateHeure,
        type: form.type,
        lieu: form.type === 'PRESENTIEL' ? form.lieu.trim() : null,
        lienVisio: form.type === 'EN_LIGNE' ? form.lienVisio.trim() : null,
      })
      toast(t('interviews.planned'))
      onDone?.()
      onClose()
    } catch (err) {
      setError(err)
    } finally {
      setSending(false)
    }
  }

  return (
    <Modal title={`${t('interviews.planTitle')} · ${t('recruiter.student')} ${app.studentId}`} onClose={onClose}>
      {existing.data?.length > 0 && (
        <div className="feedback-box">
          <strong className="small">{t('interviews.existing')}</strong>
          {existing.data.map((i) => (
            <span key={i.id} className="muted small">
              {formatDate(i.dateHeure, true)} · {t(`interviews.types.${i.type}`)} · <StatusBadge status={i.statut} />
            </span>
          ))}
        </div>
      )}
      <form onSubmit={submit} className="form">
        <label className="field">
          <span>{t('interviews.date')}</span>
          <input type="datetime-local" required min={minDate()} value={form.dateHeure} onChange={set('dateHeure')} />
        </label>
        <fieldset className="field">
          <span>{t('interviews.type')}</span>
          <div className="choice-row">
            {TYPES.map((ty) => (
              <button type="button" key={ty} className={`btn btn-ghost sm ${form.type === ty ? 'on' : ''}`}
                      onClick={() => setForm((f) => ({ ...f, type: ty }))}>
                {t(`interviews.types.${ty}`)}
              </button>
            ))}
          </div>
        </fieldset>
        {form.type === 'PRESENTIEL' ? (
          <label className="field">
            <span>{t('interviews.place')}</span>
            <input required maxLength={255} value={form.lieu} onChange={set('lieu')} placeholder={t('interviews.placePh')} />
          </label>
        ) : (
          <label className="field">
            <span>{t('interviews.link')}</span>
            <input required type="url" maxLength={255} value={form.lienVisio} onChange={set('lienVisio')} placeholder={t('interviews.linkPh')} />
          </label>
        )}
        {error && <div className="alert">{errorText(error)}</div>}
        <div className="form-actions">
          <button type="button" className="btn btn-ghost" onClick={onClose}>{t('apply.cancel')}</button>
          <button className="btn btn-primary" disabled={sending || !form.dateHeure}>
            <CalendarPlus size={16} />{sending ? t('interviews.saving') : t('interviews.save')}
          </button>
        </div>
      </form>
    </Modal>
  )
}
