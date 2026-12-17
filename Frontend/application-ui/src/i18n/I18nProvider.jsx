import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { messages } from './messages'

const I18nContext = createContext(null)

function initialLang() {
  const saved = localStorage.getItem('studhire.lang')
  if (saved === 'fr' || saved === 'en') return saved
  return navigator.language?.startsWith('en') ? 'en' : 'fr'
}

export function I18nProvider({ children }) {
  const [lang, setLang] = useState(initialLang)

  useEffect(() => {
    localStorage.setItem('studhire.lang', lang)
    document.documentElement.lang = lang
  }, [lang])

  // t('apps.title') -> texte dans la langue courante (repli sur le français)
  const t = useCallback((key) => {
    const get = (dict) => key.split('.').reduce((o, k) => (o == null ? o : o[k]), dict)
    return get(messages[lang]) ?? get(messages.fr) ?? key
  }, [lang])

  const formatDate = useCallback((value, withTime = false) => {
    if (!value) return ''
    const d = new Date(value)
    if (Number.isNaN(d.getTime())) return String(value)
    return d.toLocaleDateString(lang === 'fr' ? 'fr-FR' : 'en-GB', {
      day: 'numeric', month: 'short', year: 'numeric',
      ...(withTime ? { hour: '2-digit', minute: '2-digit' } : {}),
    })
  }, [lang])

  const value = useMemo(() => ({ lang, setLang, t, formatDate }), [lang, t, formatDate])
  return <I18nContext.Provider value={value}>{children}</I18nContext.Provider>
}

export const useI18n = () => useContext(I18nContext)
