import { Sparkles } from 'lucide-react'
import { aiApi } from '../api/services'
import { useAsync } from '../api/useAsync'
import { useI18n } from '../i18n/I18nProvider'
import { AiNotice, ScoreBar, isNumericId } from '../components/ai'
import { Loader } from '../components/ui'

// "Meilleurs candidats (IA)" : pour chaque offre de l'entreprise, les CV classés par score
export default function AiCandidates({ companyId }) {
  const { t } = useI18n()
  const numeric = isNumericId(companyId)
  const best = useAsync(() => (numeric ? aiApi.company(companyId) : Promise.resolve([])), [companyId, numeric])

  return (
    <>
      <h2 className="section-title"><Sparkles size={18} className="accent" /> {t('ai.bestCandidates')}</h2>
      {!numeric ? <AiNotice text={t('ai.uuid')} /> : best.loading ? <Loader /> :
        best.error ? <AiNotice error={best.error} /> :
        best.data.length === 0 ? <AiNotice text={t('recruiter.noOffers')} /> : (
          <div className="cand-list">
            {best.data.map((o) => (
              <div key={o.offerId} className="cand">
                <strong>{o.offerTitle}</strong>
                {o.candidates.length === 0 ? <span className="muted small">{t('ai.noCandidates')}</span> : (
                  <ol className="ai-ranking">
                    {o.candidates.map((c) => (
                      <li key={c.cvId}>
                        <span className="small"><b>{t('recruiter.student')} {c.studentId}</b> · {t('recruiter.cv')} #{c.cvId}</span>
                        <ScoreBar score={c.score} />
                        <span className="muted small">{c.reason}</span>
                      </li>
                    ))}
                  </ol>
                )}
              </div>
            ))}
          </div>
        )}
    </>
  )
}
