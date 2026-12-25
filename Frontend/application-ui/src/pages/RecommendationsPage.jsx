import { ChevronRight, Sparkles } from 'lucide-react'
import { Link } from 'react-router-dom'
import { aiApi, cvsApi, offersApi } from '../api/services'
import { useAsync } from '../api/useAsync'
import { useAuth } from '../auth/AuthProvider'
import { useI18n } from '../i18n/I18nProvider'
import OfferArt from '../components/OfferArt'
import { AiNotice, ScoreBar, SkillChips, isNumericId } from '../components/ai'
import { EmptyState, Loader } from '../components/ui'

// Recommandations IA d'un étudiant : offres triées par score + analyse de son CV
export default function RecommendationsPage() {
  const { user } = useAuth()
  const { t } = useI18n()
  const numeric = isNumericId(user.id)

  return (
    <div className="page">
      <h1 className="page-title"><Sparkles size={26} className="accent" /> {t('ai.title')}</h1>
      <p className="muted">{t('ai.subtitle')}</p>
      {numeric ? <><CvAnalysis studentId={user.id} /><Recommendations studentId={user.id} /></>
        : <AiNotice text={t('ai.uuid')} />}
    </div>
  )
}

function Recommendations({ studentId }) {
  const { t } = useI18n()
  const recos = useAsync(async () => {
    const list = await aiApi.recommendations(studentId, 5)
    // On complète chaque recommandation avec l'offre (titre, lieu…) lue dans offer-service
    const offers = await Promise.all(list.map((r) => offersApi.get(r.offerId).catch(() => null)))
    return list.map((r, i) => ({ ...r, offer: offers[i] }))
  }, [studentId])

  return (
    <>
      <h2 className="section-title">{t('ai.recommended')}</h2>
      {recos.loading ? <Loader /> : recos.error ? <AiNotice error={recos.error} /> :
        recos.data.length === 0 ? <EmptyState text={t('ai.none')} /> : (
          <ul className="app-list">
            {recos.data.map((r) => (
              <li key={r.offerId}>
                <Link className="app-row" to={`/offers/${r.offerId}`}>
                  {r.offer && <div className="app-thumb"><OfferArt offer={r.offer} /></div>}
                  <div className="app-main">
                    <strong>{r.offer?.title || `${t('apps.offer')} #${r.offerId}`}</strong>
                    {r.offer && <span className="muted small">{r.offer.location} · {t(`types.${r.offer.type}`)}</span>}
                    <ScoreBar score={r.compatibilityScore} />
                    <span className="muted small">{r.reason}</span>
                  </div>
                  <ChevronRight size={20} className="muted" />
                </Link>
              </li>
            ))}
          </ul>
        )}
    </>
  )
}

function CvAnalysis({ studentId }) {
  const { t } = useI18n()
  const analysis = useAsync(async () => {
    const cvs = await cvsApi.byStudent(studentId)
    const cv = Array.isArray(cvs) ? cvs[0] : cvs
    if (!cv) return null
    return aiApi.cvAnalysis(cv.id)
  }, [studentId])

  return (
    <div className="ai-card">
      <h3>{t('ai.cvAnalysis')}</h3>
      {analysis.loading ? <Loader /> : analysis.error ? <AiNotice error={analysis.error} /> :
        !analysis.data ? <AiNotice text={t('ai.noCv')} /> : (
          <>
            <p className="small"><b>{t('ai.level')} :</b> {t(`ai.levels.${analysis.data.experienceLevel}`)}</p>
            <span className="muted small">{t('ai.extracted')}</span>
            <SkillChips skills={analysis.data.extractedSkills} />
          </>
        )}
    </div>
  )
}
