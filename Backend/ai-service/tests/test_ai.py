"""Tests : calcul du score + endpoints avec de faux cv-service / offer-service."""
import os

os.environ.update(SECURITY_ENABLED="false", EUREKA_ENABLED="false", RABBITMQ_ENABLED="false",
                  DATABASE_URL="sqlite:///./test_ai.db")

import pytest
from fastapi.testclient import TestClient

from app import clients
from app.database import Base, SessionLocal, engine
from app.main import app
from app.scoring import compute_compatibility, experience_level
from app.service import clear_recommendations

STUDENT = "3f2a9c1e-5b7d-4e8a-9c21-7d4e5f6a8b90"   # id Keycloak (UUID)
CV = {"id": 1, "studentId": STUDENT, "title": "Developpeur Java",
      "summary": "Etudiant passionne par le backend et Docker",
      "skills": [{"skillName": "Java", "level": "ADVANCED"},
                 {"skillName": "Spring Boot", "level": "INTERMEDIATE"}]}
OFFERS = [
    {"id": 2, "companyId": 7, "title": "Stage PFE backend Java", "description": "API Spring Boot",
     "requiredSkills": ["Java", "Spring Boot", "Docker"], "status": "OPEN"},
    {"id": 3, "companyId": 7, "title": "Stage Angular", "description": "Front-end",
     "requiredSkills": ["Angular"], "status": "OPEN"},
    {"id": 4, "companyId": 8, "title": "Offre fermee", "requiredSkills": ["Java"], "status": "CLOSED"},
]
FAKE = {("cv-service", "/api/cvs/1"): CV, ("cv-service", f"/api/cvs/student/{STUDENT}"): [CV],
        ("cv-service", "/api/cvs"): [CV], ("offer-service", "/api/offers"): OFFERS,
        ("offer-service", "/api/offers/company/7"): OFFERS[:2]}
FAKE.update({("offer-service", f"/api/offers/{o['id']}"): o for o in OFFERS})


@pytest.fixture(autouse=True)
def fake_services(monkeypatch):
    def fake_get(app_name, path, token):
        if app_name == "user-service":
            raise clients.ServiceUnavailable("absent")
        if (app_name, path) not in FAKE:
            raise clients.NotFound(path)
        return FAKE[(app_name, path)]
    monkeypatch.setattr(clients, "_get", fake_get)
    Base.metadata.create_all(engine)
    db = SessionLocal(); clear_recommendations(db); db.close()


api = TestClient(app)


def test_score_explicable():
    r = compute_compatibility(CV, OFFERS[0])
    assert r["matchedSkills"] == ["Java", "Spring Boot"]
    assert r["missingSkills"] == ["Docker"]
    assert 46 < r["score"] <= 77          # 70 % x 2/3 = 46.7 + part texte
    assert "2/3" in r["reason"]


def test_niveau_experience():
    assert experience_level(CV) == "INTERMEDIAIRE"   # (3 + 2) / 2 = 2.5


def test_match_200_et_404():
    assert api.get(f"/api/ai/match/{STUDENT}/offer/2").status_code == 200
    assert api.get(f"/api/ai/match/{STUDENT}/offer/99").status_code == 404
    assert api.get("/api/ai/match/99/offer/2").status_code == 404


def test_recommandations_etudiant_triees_sans_offre_fermee():
    body = api.get(f"/api/ai/recommendations/student/{STUDENT}").json()
    assert [r["offerId"] for r in body] == [2, 3]
    assert body[0]["compatibilityScore"] > body[1]["compatibilityScore"]


def test_recommandations_entreprise():
    body = api.get("/api/ai/recommendations/company/7").json()
    assert body[0]["offerId"] == 2 and body[0]["candidates"][0]["studentId"] == STUDENT


def test_analyse_cv_extrait_docker_du_texte():
    body = api.get("/api/ai/cv-analysis/1").json()
    assert "Docker" in body["extractedSkills"]        # trouve dans le resume, pas dans la liste
    assert body["experienceLevel"] == "INTERMEDIAIRE"


def test_503_si_service_arrete(monkeypatch):
    def down(*a):
        raise clients.ServiceUnavailable("cv-service ne repond pas")
    monkeypatch.setattr(clients, "_get", down)
    assert api.get(f"/api/ai/match/{STUDENT}/offer/2").status_code == 503


def test_securite_401_et_403(monkeypatch):
    from app import config, security
    monkeypatch.setattr(config, "SECURITY_ENABLED", True)
    assert api.get("/api/ai/recommendations/company/7").status_code == 401      # sans jeton

    class FakeKey:
        key = "x"
    monkeypatch.setattr(security._jwks, "get_signing_key_from_jwt", lambda t: FakeKey())
    monkeypatch.setattr(security.jwt, "decode", lambda *a, **k: {"realm_access": {"roles": ["ETUDIANT"]}})
    h = {"Authorization": "Bearer faux"}
    assert api.get("/api/ai/recommendations/company/7", headers=h).status_code == 403  # etudiant
    assert api.get(f"/api/ai/recommendations/student/{STUDENT}", headers=h).status_code == 200


def test_competence_du_resume_comptee():
    """Docker n'est pas declare dans les skills du CV mais apparait dans le resume : il compte."""
    r = api.get(f"/api/ai/match/{STUDENT}/offer/2").json()
    assert r["matchedSkills"] == ["Java", "Spring Boot", "Docker"]
    assert r["missingSkills"] == []


def test_profil_user_service_en_erreur_ignore(monkeypatch):
    """Si user-service repond une erreur (ex. 400), les recommandations sont quand meme calculees."""
    import httpx
    real = clients._get

    def fake(app_name, path, token):
        if app_name == "user-service":
            raise httpx.HTTPStatusError("400", request=None, response=None)
        return real(app_name, path, token)
    monkeypatch.setattr(clients, "_get", fake)
    assert api.get(f"/api/ai/recommendations/student/{STUDENT}").status_code == 200
