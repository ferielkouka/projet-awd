import { LogOut, Monitor, Moon, Sun } from 'lucide-react'
import { useAuth } from '../auth/AuthProvider'
import { useI18n } from '../i18n/I18nProvider'
import { useTheme } from '../theme/ThemeProvider'
import { initials } from '../components/OfferArt'

export default function ProfilePage() {
  const { user, logout, mode } = useAuth()
  const { t, lang, setLang } = useI18n()
  const { preference, setPreference } = useTheme()
  const roleLabel = { ETUDIANT: t('login.student'), ENTREPRISE: t('login.recruiter'), ADMIN: t('login.admin') }

  return (
    <div className="page narrow">
      <h1 className="page-title">{t('profile.title')}</h1>
      <div className="profile-card">
        <div className="avatar lg">{initials(user.name)}</div>
        <div>
          <strong>{user.name}</strong>
          <span className="muted small">{t('profile.role')} : {user.roles.map((r) => roleLabel[r] || r).join(', ')}</span>
          <span className="muted small mono">{t('profile.id')} : {user.id}</span>
        </div>
      </div>

      <section className="settings">
        <h3>{t('profile.language')}</h3>
        <div className="segmented">
          <button className={lang === 'fr' ? 'on' : ''} onClick={() => setLang('fr')}>🇫🇷 Français</button>
          <button className={lang === 'en' ? 'on' : ''} onClick={() => setLang('en')}>🇬🇧 English</button>
        </div>
        <h3>{t('profile.theme')}</h3>
        <div className="segmented">
          <button className={preference === 'light' ? 'on' : ''} onClick={() => setPreference('light')}><Sun size={16} />{t('profile.light')}</button>
          <button className={preference === 'dark' ? 'on' : ''} onClick={() => setPreference('dark')}><Moon size={16} />{t('profile.dark')}</button>
          <button className={preference === 'system' ? 'on' : ''} onClick={() => setPreference('system')}><Monitor size={16} />{t('profile.system')}</button>
        </div>
        <p className="muted small">{t('profile.mode')} : <b>{mode}</b></p>
      </section>

      <button className="btn btn-danger block" onClick={logout}><LogOut size={16} />{t('profile.logout')}</button>
    </div>
  )
}
