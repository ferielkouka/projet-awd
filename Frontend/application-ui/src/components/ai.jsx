import { Sparkles } from 'lucide-react'
import { useI18n } from '../i18n/I18nProvider'
import { useErrorText } from './ui'

// Identifiant d'entreprise : un nombre (company-service).
export const isNumericId = (id) => /^\d+$/.test(String(id ?? ''))

// Identifiant d'étudiant accepté par l'ai-service : UUID Keycloak (ou id numérique en mode démo).
export const isStudentId = (id) => /^[A-Za-z0-9-]{1,64}$/.test(String(id ?? ''))

// Barre de score 0-100 : rouge < 40, orange < 70, vert sinon.
export function ScoreBar({ score }) {
  const value = Math.max(0, Math.min(100, Number(score) || 0))
  const level = value >= 70 ? 'high' : value >= 40 ? 'mid' : 'low'
  return (
    <div className="ai-score">
      <div className="ai-bar"><span className={`ai-fill ai-${level}`} style={{ width: `${value}%` }} /></div>
      <b className={`ai-value ai-text-${level}`}>{Math.round(value)} %</b>
    </div>
  )
}

// Message court quand l'IA ne répond pas : la page reste utilisable.
export function AiNotice({ error, text }) {
  const { t } = useI18n()
  const errorText = useErrorText()
  let msg = text
  if (!msg && error) {
    if ([0, 502, 503, 504].includes(error.status)) msg = t('ai.down')
    else if (error.status === 404) msg = t('ai.noCv')
    else msg = errorText(error)
  }
  return <p className="ai-notice"><Sparkles size={15} /> {msg}</p>
}

export function SkillChips({ skills, kind = 'soft' }) {
  if (!skills?.length) return null
  return <div className="chips">{skills.map((s) => <span key={s} className={`chip chip-${kind}`}>{s}</span>)}</div>
}
