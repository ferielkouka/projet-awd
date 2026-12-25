import { Sparkles } from 'lucide-react'
import { aiApi } from '../api/services'
import { useAsync } from '../api/useAsync'
import { useAuth } from '../auth/AuthProvider'
import { useI18n } from '../i18n/I18nProvider'
import { AiNotice, ScoreBar, SkillChips, isNumericId } from '../components/ai'
import { Loader } from '../components/ui'

// Carte "Compatibilité IA" sur le détail d'une offre (étudiant connecté)
export default function AiMatchCard({ offerId }) {
  const { user } = useAuth()
  const { t } = useI18n()
  const numeric = isNumericId(user.id)
  const match = useAsync(() => (numeric ? aiApi.match(user.id, offerId) : Promise.resolve(null)), [user.id, offerId, numeric])

  return (
    <div className="ai-card">
      <h3><Sparkles size={18} className="accent" /> {t('ai.compat')}</h3>
      {!numeric ? <AiNotice text={t('ai.uuid')} /> : match.loading ? <Loader /> :
        match.error ? <AiNotice error={match.error} /> : (
          <>
            <ScoreBar score={match.data.score} />
            {match.data.matchedSkills.length > 0 && <>
              <span className="muted small">{t('ai.matched')}</span>
              <SkillChips skills={match.data.matchedSkills} kind="ok" />
            </>}
            {match.data.missingSkills.length > 0 && <>
              <span className="muted small">{t('ai.missing')}</span>
              <SkillChips skills={match.data.missingSkills} kind="missing" />
            </>}
            <p className="muted small">{t('ai.similarity')} : {Math.round(match.data.textSimilarity * 100)} %</p>
            <p className="muted small">{t('ai.hint')}</p>
          </>
        )}
    </div>
  )
}
