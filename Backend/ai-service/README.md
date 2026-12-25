# ai-service – AI Recommendation Service (StudHire)

Service avancé : recommande des offres aux étudiants, les meilleurs candidats aux entreprises,
et donne un **score de compatibilité explicable** (compétences trouvées / manquantes).
**Python 3.13 · FastAPI · scikit-learn (TF-IDF) · SQLAlchemy · Eureka · RabbitMQ · Keycloak** – port **8087**.

## Score
`score = 70 % × couverture des compétences + 30 % × similarité des textes (TF-IDF + cosinus)`

## Endpoints (Swagger : http://localhost:8087/swagger-ui.html)
| Endpoint | Rôles | Codes |
|---|---|---|
| GET /api/ai/recommendations/student/{studentId}?top=5 | ETUDIANT, ADMIN | 200, 401, 403, 404, 503 |
| GET /api/ai/match/{studentId}/offer/{offerId} | ETUDIANT, ENTREPRISE, ADMIN | 200, 401, 403, 404, 503 |
| GET /api/ai/recommendations/company/{companyId}?top=5 | ENTREPRISE, ADMIN | 200, 401, 403, 503 |
| GET /api/ai/cv-analysis/{cvId} | ETUDIANT, ENTREPRISE, ADMIN | 200, 401, 403, 404, 503 |

## Communication
- **Synchrone (REST)** : cv-service `/api/cvs/...`, offer-service `/api/offers/...`, user-service `/api/users/{id}` (optionnel), adresses trouvées dans Eureka, jeton JWT retransmis.
- **Asynchrone (RabbitMQ)** : écoute `offer.published` sur l'exchange `studhire.events` (file `ai-service.offer-published`) → les recommandations enregistrées sont effacées et recalculées au prochain appel. *offer-service doit publier cet événement.*

## Données (base privée)
Tables `recommendation` (studentId, offerId, compatibilityScore, reason) et `cv_analysis` (cvId, extractedSkills, experienceLevel).
Local : SQLite `ai.db` par défaut. Docker : PostgreSQL `ai_db` via `DATABASE_URL`.

## Lancer en local (Windows)
```
cd Backend\ai-service
python -m venv venv
venv\Scripts\activate
pip install -r requirements.txt
set SECURITY_ENABLED=false
python -m uvicorn app.main:app --port 8087
```
Variables : `EUREKA_URL`, `EUREKA_ENABLED`, `DATABASE_URL`, `KEYCLOAK_ISSUER_URI`, `KEYCLOAK_JWKS_URI`, `SECURITY_ENABLED`, `RABBITMQ_HOST`, `RABBITMQ_ENABLED`.

## Tests
`python -m pytest -q` (8 tests : score, niveau, 200/404/503, 401/403, recommandations, analyse CV).
