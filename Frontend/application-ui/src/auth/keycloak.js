import Keycloak from 'keycloak-js'

export const AUTH_MODE = import.meta.env.VITE_AUTH_MODE === 'keycloak' ? 'keycloak' : 'demo'

export const keycloak = AUTH_MODE === 'keycloak'
  ? new Keycloak({
      url: import.meta.env.VITE_KEYCLOAK_URL || 'http://localhost:8180',
      realm: import.meta.env.VITE_KEYCLOAK_REALM || 'studhire',
      clientId: import.meta.env.VITE_KEYCLOAK_CLIENT_ID || 'studhire-frontend',
    })
  : null
