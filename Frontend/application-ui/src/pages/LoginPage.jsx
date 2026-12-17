import { useState } from 'react'
import { Building2, GraduationCap, KeyRound, ShieldCheck } from 'lucide-react'
import { useAuth } from '../auth/AuthProvider'
import { useI18n } from '../i18n/I18nProvider'
import { Toggles } from '../components/Layout'

export default function LoginPage() {
  const { mode, login, loginDemo } = useAuth()
  const { t } = useI18n()
  const [studentId, setStudentId] = useState('4')
  const [companyId, setCompanyId] = useState('1')

  return (
    <div className="login">
      <div className="login-top"><span className="brand">StudHire</span><Toggles /></div>
      <section className="login-hero">
        <h1>
          {t('login.titleA')} <span className="hl-pill">🎓</span> <span className="accent">{t('login.titleHighlight')}</span>{' '}
          <span className="hl-pill dark">💼</span> {t('login.titleB')}
        </h1>
        <p className="muted">{t('login.subtitle')}</p>
      </section>

      {mode === 'keycloak' ? (
        <div className="login-actions">
          <button className="btn btn-primary btn-lg" onClick={login}><KeyRound size={18} />{t('login.keycloak')}</button>
        </div>
      ) : (
        <div className="login-actions">
          <div className="divider"><span>{t('login.demoTitle')}</span></div>
          <p className="muted small center">{t('login.demoHint')}</p>

          <div className="demo-row">
            <label className="field grow">
              <span>{t('login.studentId')}</span>
              <input value={studentId} onChange={(e) => setStudentId(e.target.value)} />
            </label>
            <button className="btn btn-white" disabled={!studentId.trim()}
                    onClick={() => loginDemo({ id: studentId.trim(), name: `${t('login.student')} ${studentId.trim()}`, roles: ['ETUDIANT'], companyId: '' })}>
              <GraduationCap size={18} />{t('login.student')}
            </button>
          </div>

          <div className="demo-row">
            <label className="field grow">
              <span>{t('login.companyId')}</span>
              <input value={companyId} onChange={(e) => setCompanyId(e.target.value)} />
            </label>
            <button className="btn btn-white" disabled={!companyId.trim()}
                    onClick={() => loginDemo({ id: `recruteur-${companyId.trim()}`, name: `${t('login.recruiter')} #${companyId.trim()}`, roles: ['ENTREPRISE'], companyId: companyId.trim() })}>
              <Building2 size={18} />{t('login.recruiter')}
            </button>
          </div>

          <button className="btn btn-primary btn-lg"
                  onClick={() => loginDemo({ id: 'admin', name: 'Admin', roles: ['ADMIN'], companyId: '' })}>
            <ShieldCheck size={18} />{t('login.admin')}
          </button>
        </div>
      )}
    </div>
  )
}
