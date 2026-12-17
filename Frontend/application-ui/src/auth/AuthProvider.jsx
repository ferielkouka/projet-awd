import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { AUTH_MODE, keycloak } from './keycloak'
import { setAuthSource } from '../api/client'

const AuthContext = createContext(null)
const DEMO_KEY = 'studhire.demoUser'

const ROLE_ALIASES = {
  ETUDIANT: 'ETUDIANT', STUDENT: 'ETUDIANT', CANDIDAT: 'ETUDIANT', USER: 'ETUDIANT',
  ENTREPRISE: 'ENTREPRISE', COMPANY: 'ENTREPRISE', RECRUITER: 'ENTREPRISE', RECRUTEUR: 'ENTREPRISE',
  ADMIN: 'ADMIN',
}

// Même normalisation des rôles que le backend (Role.parse)
function rolesFromToken(parsed) {
  const raw = [...(parsed?.realm_access?.roles || [])]
  Object.values(parsed?.resource_access || {}).forEach((c) => raw.push(...(c.roles || [])))
  return [...new Set(raw.map((r) => ROLE_ALIASES[String(r).toUpperCase().replace(/^ROLE_/, '')]).filter(Boolean))]
}

function userFromKeycloak() {
  const p = keycloak.tokenParsed || {}
  return {
    id: p.sub,
    name: p.given_name || p.preferred_username || p.name || 'StudHire',
    roles: rolesFromToken(p),
    companyId: p.companyId != null ? String(p.companyId) : '',
  }
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [ready, setReady] = useState(AUTH_MODE === 'demo')

  useEffect(() => {
    if (AUTH_MODE === 'demo') {
      const saved = localStorage.getItem(DEMO_KEY)
      if (saved) setUser(JSON.parse(saved))
      return
    }
    keycloak
      .init({ onLoad: 'check-sso', pkceMethod: 'S256', checkLoginIframe: false })
      .then((authenticated) => { if (authenticated) setUser(userFromKeycloak()) })
      .catch((e) => console.error('Keycloak indisponible', e))
      .finally(() => setReady(true))
    keycloak.onTokenExpired = () => keycloak.updateToken(30).catch(() => keycloak.login())
  }, [])

  // Le client API lit toujours l'identité courante (token Keycloak ou en-têtes de démo).
  // Mis à jour pendant le rendu (et non dans un effet) : les pages enfants chargent leurs
  // données dans leurs propres effets, qui s'exécutent AVANT ceux du parent.
  setAuthSource(async () => {
    if (AUTH_MODE === 'keycloak') {
      if (!keycloak.authenticated) return {}
      await keycloak.updateToken(30).catch(() => {})
      return { Authorization: `Bearer ${keycloak.token}` }
    }
    if (!user) return {}
    const h = { 'X-User-Id': user.id, 'X-User-Roles': user.roles.join(',') }
    if (user.companyId) h['X-Company-Id'] = user.companyId
    return h
  })

  const loginDemo = useCallback((profile) => {
    localStorage.setItem(DEMO_KEY, JSON.stringify(profile))
    setUser(profile)
  }, [])

  const login = useCallback(() => keycloak?.login(), [])

  const logout = useCallback(() => {
    localStorage.removeItem(DEMO_KEY)
    setUser(null)
    if (AUTH_MODE === 'keycloak') keycloak.logout({ redirectUri: window.location.origin })
  }, [])

  const value = useMemo(() => ({
    user, ready, mode: AUTH_MODE, login, loginDemo, logout,
    isStudent: !!user?.roles.includes('ETUDIANT'),
    isRecruiter: !!user?.roles.includes('ENTREPRISE') || !!user?.roles.includes('ADMIN'),
  }), [user, ready, login, loginDemo, logout])
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export const useAuth = () => useContext(AuthContext)
