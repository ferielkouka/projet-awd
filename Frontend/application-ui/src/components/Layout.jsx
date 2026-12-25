import { Briefcase, Bookmark, Building2, CalendarCheck, Home, Languages, Moon, Sparkles, Sun, User } from 'lucide-react'
import { NavLink, Outlet } from 'react-router-dom'
import { useAuth } from '../auth/AuthProvider'
import { useI18n } from '../i18n/I18nProvider'
import { useTheme } from '../theme/ThemeProvider'
import { initials } from './OfferArt'

export function Toggles() {
  const { lang, setLang } = useI18n()
  const { theme, toggle } = useTheme()
  return (
    <div className="toggles">
      <button className="icon-btn" onClick={() => setLang(lang === 'fr' ? 'en' : 'fr')}
              aria-label={lang === 'fr' ? 'Switch to English' : 'Passer en français'}>
        <Languages size={18} /><span className="lang-code">{lang.toUpperCase()}</span>
      </button>
      <button className="icon-btn" onClick={toggle} aria-label="Dark / Light">
        {theme === 'dark' ? <Sun size={18} /> : <Moon size={18} />}
      </button>
    </div>
  )
}

function greetingKey() {
  const h = new Date().getHours()
  return h < 12 ? 'morning' : h < 18 ? 'afternoon' : 'evening'
}

export default function Layout() {
  const { user, isStudent, isRecruiter } = useAuth()
  const { t } = useI18n()

  const items = [
    ...(isStudent ? [
      { to: '/', icon: Home, label: t('nav.home'), end: true },
      { to: '/applications', icon: Briefcase, label: t('nav.applications') },
      { to: '/saved', icon: Bookmark, label: t('nav.saved') },
      { to: '/recommendations', icon: Sparkles, label: t('nav.ai') },
    ] : []),
    ...(isRecruiter ? [{ to: '/recruiter', icon: Building2, label: t('nav.recruiter') }] : []),
    ...(isStudent || isRecruiter ? [{ to: '/interviews', icon: CalendarCheck, label: t('nav.interviews') }] : []),
    { to: '/profile', icon: User, label: t('nav.profile') },
  ]

  return (
    <div className="app">
      <header className="topbar">
        <div className="who">
          <div className="avatar">{initials(user?.name) || 'S'}</div>
          <div>
            <span className="muted small">{t(`greeting.${greetingKey()}`)}</span>
            <strong>{user?.name}</strong>
          </div>
        </div>
        <Toggles />
      </header>
      <main className="content"><Outlet /></main>
      <nav className="bottom-nav" aria-label="Navigation">
        {items.map(({ to, icon: Icon, label, end }) => (
          <NavLink key={to} to={to} end={end} className={({ isActive }) => `nav-item ${isActive ? 'active' : ''}`}>
            <Icon size={20} /><span>{label}</span>
          </NavLink>
        ))}
      </nav>
    </div>
  )
}
