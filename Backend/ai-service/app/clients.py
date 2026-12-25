"""
Clients REST synchrones (equivalent des @FeignClient en Spring).
L'adresse de chaque service est trouvee dans Eureka par son nom.
Le jeton JWT de l'utilisateur est retransmis (token relay).
"""
import httpx

from app import config


class ServiceUnavailable(Exception):
    """Le service appele est arrete ou absent de Eureka -> 503."""


class NotFound(Exception):
    """La ressource demandee n'existe pas dans l'autre service -> 404."""


def _base_url(app_name: str) -> str:
    if not config.EUREKA_ENABLED:
        return config.SERVICE_URLS[app_name]
    try:
        r = httpx.get(f"{config.EUREKA_URL}/apps/{app_name.upper()}",
                      headers={"Accept": "application/json"}, timeout=3)
        r.raise_for_status()
        instances = r.json()["application"]["instance"]
        up = [i for i in instances if i["status"] == "UP"]
        inst = up[0]
        return f"http://{inst['ipAddr']}:{inst['port']['$']}"
    except Exception as e:
        raise ServiceUnavailable(f"{app_name} introuvable dans Eureka") from e


def _get(app_name: str, path: str, token: str | None):
    headers = {"Authorization": token} if token else {}
    try:
        r = httpx.get(_base_url(app_name) + path, headers=headers, timeout=5)
    except httpx.HTTPError as e:
        raise ServiceUnavailable(f"{app_name} ne repond pas") from e
    if r.status_code == 404:
        raise NotFound(f"Ressource introuvable dans {app_name} : {path}")
    if r.status_code >= 500:
        raise ServiceUnavailable(f"{app_name} en erreur ({r.status_code})")
    r.raise_for_status()
    return r.json()


class UserServiceClient:
    def get_student_profile(self, student_id: int, token=None):
        """Profil etudiant. Optionnel : si user-service est absent, on continue sans."""
        try:
            return _get("user-service", f"/api/users/{student_id}", token)
        except (ServiceUnavailable, NotFound):
            return None


class CVServiceClient:
    def get_cv(self, cv_id: int, token=None):
        return _get("cv-service", f"/api/cvs/{cv_id}", token)

    def get_cv_of_student(self, student_id: int, token=None):
        cvs = _get("cv-service", f"/api/cvs/student/{student_id}", token)
        if not cvs:
            raise NotFound(f"Aucun CV pour l'etudiant {student_id}")
        return cvs[0]

    def get_all_cvs(self, token=None):
        return _get("cv-service", "/api/cvs", token)


class OfferServiceClient:
    def get_offer(self, offer_id: int, token=None):
        return _get("offer-service", f"/api/offers/{offer_id}", token)

    def get_all_offers(self, token=None):
        return _get("offer-service", "/api/offers", token)

    def get_company_offers(self, company_id: int, token=None):
        return _get("offer-service", f"/api/offers/company/{company_id}", token)
