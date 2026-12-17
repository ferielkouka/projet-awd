import { useEffect, useState } from 'react'
import { FileText, Send } from 'lucide-react'
import { applicationsApi, cvsApi } from '../api/services'
import { useAuth } from '../auth/AuthProvider'
import { useI18n } from '../i18n/I18nProvider'
import { Modal, useErrorText, useToast } from '../components/ui'

export default function ApplyModal({ offer, onClose, onDone }) {
  const { user } = useAuth()
  const { t } = useI18n()
  const toast = useToast()
  const errorText = useErrorText()
  const [cvs, setCvs] = useState(null)
  const [cvError, setCvError] = useState(false)
  const [cvId, setCvId] = useState('')
  const [letter, setLetter] = useState('')
  const [sending, setSending] = useState(false)
  const [error, setError] = useState(null)

  useEffect(() => {
    // cv-service : GET /api/cvs/student/{studentId}. Si l'id n'est pas numérique (UUID Keycloak),
    // cv-service répond 400 : on laisse alors saisir le numéro du CV.
    cvsApi.byStudent(user.id)
      .then((list) => { setCvs(list); if (list.length) setCvId(String(list[0].id)) })
      .catch(() => { setCvError(true); setCvs([]) })
  }, [user.id])

  const submit = async (e) => {
    e.preventDefault()
    setSending(true); setError(null)
    try {
      await applicationsApi.submit({ offerId: offer.id, cvId: Number(cvId), lettreMotivation: letter.trim() || null })
      toast(t('apply.success'))
      onDone()
    } catch (err) {
      setError(err)
    } finally {
      setSending(false)
    }
  }

  return (
    <Modal title={t('apply.title')} onClose={onClose}>
      <form onSubmit={submit} className="form">
        <p className="muted">{offer.title}</p>
        <fieldset className="field">
          <span>{t('apply.chooseCv')}</span>
          {cvs === null ? <span className="muted small">{t('common.loading')}</span> : cvs.length > 0 ? (
            <div className="cv-list">
              {cvs.map((cv) => (
                <label key={cv.id} className={`cv-option ${String(cv.id) === cvId ? 'on' : ''}`}>
                  <input type="radio" name="cv" value={cv.id} checked={String(cv.id) === cvId} onChange={() => setCvId(String(cv.id))} />
                  <FileText size={18} />
                  <span><b>{cv.title}</b><small className="muted">#{cv.id}</small></span>
                </label>
              ))}
            </div>
          ) : (
            <>
              <span className="muted small">{cvError ? t('apply.cvLoadError') : t('apply.noCv')}</span>
              <input type="number" min="1" required placeholder={t('apply.cvManual')} value={cvId} onChange={(e) => setCvId(e.target.value)} />
            </>
          )}
        </fieldset>
        <label className="field">
          <span>{t('apply.letter')}</span>
          <textarea rows={5} maxLength={2000} value={letter} onChange={(e) => setLetter(e.target.value)} placeholder={t('apply.letterPh')} />
          <small className="muted right">{letter.length}/2000</small>
        </label>
        {error && <div className="alert">{errorText(error)}</div>}
        <div className="form-actions">
          <button type="button" className="btn btn-ghost" onClick={onClose}>{t('apply.cancel')}</button>
          <button className="btn btn-primary" disabled={sending || !cvId}>
            <Send size={16} />{sending ? t('apply.sending') : t('apply.send')}
          </button>
        </div>
      </form>
    </Modal>
  )
}
