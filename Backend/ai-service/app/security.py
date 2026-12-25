"""
Securite Keycloak : verifie le jeton JWT (signature avec les cles publiques du realm)
et les roles du claim realm_access.roles. 401 sans jeton valide, 403 si mauvais role.
"""
import jwt
from fastapi import Header, HTTPException

from app import config

_jwks = jwt.PyJWKClient(config.KEYCLOAK_JWKS_URI)


def require_roles(*roles):
    def checker(authorization: str | None = Header(default=None)):
        if not config.SECURITY_ENABLED:
            return authorization
        if not authorization or not authorization.startswith("Bearer "):
            raise HTTPException(401, "Jeton manquant")
        token = authorization.removeprefix("Bearer ")
        try:
            key = _jwks.get_signing_key_from_jwt(token).key
            claims = jwt.decode(token, key, algorithms=["RS256"],
                                issuer=config.KEYCLOAK_ISSUER_URI, options={"verify_aud": False})
        except Exception:
            raise HTTPException(401, "Jeton invalide")
        user_roles = claims.get("realm_access", {}).get("roles", [])
        if not any(r in user_roles for r in roles):
            raise HTTPException(403, "Acces refuse pour ce role")
        return authorization
    return checker
