import { createContext, useContext, useEffect, useMemo, useState } from 'react'

const ThemeContext = createContext(null)
// Cle v2 : le theme clair devient le defaut, meme si un ancien choix 'system' etait memorise
const THEME_KEY = 'studhire.theme.v2'

// preference : 'light' | 'dark' | 'system'
export function ThemeProvider({ children }) {
  const [preference, setPreference] = useState(() => localStorage.getItem(THEME_KEY) || 'light')
  const [systemDark, setSystemDark] = useState(() => window.matchMedia('(prefers-color-scheme: dark)').matches)

  useEffect(() => {
    const mq = window.matchMedia('(prefers-color-scheme: dark)')
    const onChange = (e) => setSystemDark(e.matches)
    mq.addEventListener('change', onChange)
    return () => mq.removeEventListener('change', onChange)
  }, [])

  const theme = preference === 'system' ? (systemDark ? 'dark' : 'light') : preference

  useEffect(() => {
    localStorage.setItem(THEME_KEY, preference)
    document.documentElement.dataset.theme = theme
  }, [preference, theme])

  const value = useMemo(() => ({
    theme, preference, setPreference,
    toggle: () => setPreference(theme === 'dark' ? 'light' : 'dark'),
  }), [theme, preference])
  return <ThemeContext.Provider value={value}>{children}</ThemeContext.Provider>
}

export const useTheme = () => useContext(ThemeContext)
