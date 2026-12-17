import { createContext, useCallback, useContext, useEffect, useState } from 'react'
import { AlertTriangle, CheckCircle2, ChevronDown, Inbox, Loader2, X } from 'lucide-react'
import { useI18n } from '../i18n/I18nProvider'

/* ---------- Toasts ---------- */
const ToastContext = createContext(() => {})
export function ToastProvider({ children }) {
  const [toasts, setToasts] = useState([])
  const push = useCallback((text, kind = 'success') => {
    const id = Math.random().toString(36).slice(2)
    setToasts((t) => [...t, { id, text, kind }])
    setTimeout(() => setToasts((t) => t.filter((x) => x.id !== id)), 3500)
  }, [])
  return (
    <ToastContext.Provider value={push}>
      {children}
      <div className="toasts" role="status" aria-live="polite">
        {toasts.map((t) => (
          <div key={t.id} className={`toast toast-${t.kind}`}>
            {t.kind === 'error' ? <AlertTriangle size={18} /> : <CheckCircle2 size={18} />}
            <span>{t.text}</span>
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  )
}
export const useToast = () => useContext(ToastContext)

/* ---------- Messages d'erreur lisibles ---------- */
export function useErrorText() {
  const { t } = useI18n()
  return (error) => {
    if (!error) return ''
    if (error.status === 0) return t('errors.network')
    if (error.detail) return error.detail
    return t(`errors.${error.status}`) !== `errors.${error.status}` ? t(`errors.${error.status}`) : t('errors.generic')
  }
}

/* ---------- États ---------- */
export function Loader({ label }) {
  const { t } = useI18n()
  return (
    <div className="state">
      <Loader2 className="spin" size={28} />
      <span>{label || t('common.loading')}</span>
    </div>
  )
}

export function ErrorState({ error, onRetry }) {
  const { t } = useI18n()
  const text = useErrorText()
  return (
    <div className="state state-error">
      <AlertTriangle size={28} />
      <span>{text(error)}</span>
      {onRetry && <button className="btn btn-ghost" onClick={onRetry}>{t('common.retry')}</button>}
    </div>
  )
}

export function EmptyState({ text, action }) {
  return (
    <div className="state">
      <Inbox size={30} />
      <span>{text}</span>
      {action}
    </div>
  )
}

/* ---------- Badge de statut ---------- */
export function StatusBadge({ status }) {
  const { t } = useI18n()
  return <span className={`badge badge-${status}`}>{t(`status.${status}`)}</span>
}

/* ---------- Accordéon (comme la maquette "Details") ---------- */
export function Accordion({ title, children, defaultOpen = false }) {
  const [open, setOpen] = useState(defaultOpen)
  return (
    <div className={`accordion ${open ? 'open' : ''}`}>
      <button className="accordion-head" onClick={() => setOpen((o) => !o)} aria-expanded={open}>
        <span>{title}</span>
        <ChevronDown size={20} className="accordion-icon" />
      </button>
      {open && <div className="accordion-body">{children}</div>}
    </div>
  )
}

/* ---------- Fenêtre modale (feuille du bas sur mobile) ---------- */
export function Modal({ title, onClose, children }) {
  const { t } = useI18n()
  useEffect(() => {
    const onKey = (e) => e.key === 'Escape' && onClose()
    window.addEventListener('keydown', onKey)
    document.body.style.overflow = 'hidden'
    return () => { window.removeEventListener('keydown', onKey); document.body.style.overflow = '' }
  }, [onClose])
  return (
    <div className="modal-backdrop" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <div className="modal" role="dialog" aria-modal="true" aria-label={title}>
        <div className="modal-head">
          <h3>{title}</h3>
          <button className="icon-btn" onClick={onClose} aria-label={t('common.close')}><X size={20} /></button>
        </div>
        {children}
      </div>
    </div>
  )
}

/* ---------- Frise de l'historique des statuts ---------- */
export function Timeline({ items }) {
  const { t, formatDate } = useI18n()
  return (
    <ol className="timeline">
      {items.map((h) => (
        <li key={h.id} className={`timeline-item tl-${h.nouveauStatut}`}>
          <span className="timeline-dot" />
          <div>
            <strong>{h.ancienStatut ? t(`status.${h.nouveauStatut}`) : t('apps.created')}</strong>
            <span className="muted small">{formatDate(h.dateChangement, true)}</span>
          </div>
        </li>
      ))}
    </ol>
  )
}
