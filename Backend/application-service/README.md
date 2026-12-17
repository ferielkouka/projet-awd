# application-service — StudHire

Microservice des **candidatures** : un étudiant postule à une offre avec un de ses CV, suit l'avancement, peut se retirer ; le recruteur de l'entreprise traite la candidature et garde des notes internes.

| | |
|---|---|
| Port | **8085** |
| Nom Eureka | `APPLICATION-SERVICE` (`spring.application.name=application-service`) |
| Base | PostgreSQL `application_db` (tables `application`, `application_status_history`, `application_note`, `outbox_event`) |
| Stack | Spring Boot 3.5.6, Spring Cloud 2025.0.0, Java 17 |
| Route Gateway | `/api/applications/**` → `lb://APPLICATION-SERVICE` |
| Swagger | http://localhost:8085/swagger-ui.html |

## Ce que couvre chaque atelier

| Atelier | Dans ce service |
|---|---|
| Workshop 1 — API REST | Ressource `/api/applications`, `201 + Location`, erreurs **Problem Details** (`application/problem+json`) 400/401/403/404/409/502/503 |
| Atelier 3 — Eureka + OpenFeign | `OfferServiceClient` → `OFFER-SERVICE`, `CVServiceClient` → `CV-SERVICE`, aucune URL en dur. Règles : offre existante (404), offre ouverte (409), CV de l'étudiant (403), pas de doublon (409, + contrainte unique en base) |
| Atelier 3 — bonus | **Resilience4j** (circuit breaker + `FallbackFactory` → 503) et **ErrorDecoder** personnalisé (`FeignConfig`) |
| RabbitMQ | Exchange topic `studhire.events`. Publie `application.submitted`, `application.status-changed`, `application.accepted`, `application.withdrawn` via le **pattern Outbox**. Consomme `interview.scheduled` |
| Keycloak | Resource Server OAuth2 : JWT obligatoire, rôles `ETUDIANT` / `ENTREPRISE` / `ADMIN`, `studentId` = `sub` du token |
| API Gateway | Route ci-dessous, Swagger agrégé via `/api/applications/v3/api-docs` si la Gateway réécrit le chemin |
| Docker / docker-compose | `Dockerfile` + `docker-compose.application.yml` |

## Endpoints

| Méthode | URI | Qui | Succès | Erreurs |
|---|---|---|---|---|
| POST | `/api/applications` | ETUDIANT | 201 | 400, 401, 403, 404, 409, 502, 503 |
| GET | `/api/applications/me` | ETUDIANT | 200 | 401 |
| GET | `/api/applications/{id}` | auteur, recruteur de l'offre, ADMIN | 200 | 403, 404 |
| GET | `/api/applications/{id}/history` | idem | 200 | 403, 404 |
| GET | `/api/applications/student/{studentId}` | l'étudiant lui-même, ADMIN | 200 | 403 |
| GET | `/api/applications/offer/{offerId}` | recruteur de l'offre, ADMIN | 200 | 403, 404 |
| PATCH (ou PUT) | `/api/applications/{id}/status` `{ "statut": "UNDER_REVIEW" }` | recruteur de l'offre, ADMIN | 200 | 400, 403, 404 |
| DELETE | `/api/applications/{id}` `{ "raison": "OTHER" }` (facultatif) | étudiant auteur | 204 | 400, 403, 404 |
| POST / GET | `/api/applications/{id}/notes` `{ "contenu": "..." }` | recruteur de l'offre, ADMIN | 201 / 200 | 400, 403, 404 |
| GET | `/api/applications?studentId=&offerId=&statut=` | ADMIN | 200 | 403 |

Transitions : `PENDING → UNDER_REVIEW → ACCEPTED | REJECTED`, `PENDING | UNDER_REVIEW → WITHDRAWN` (retrait par l'étudiant uniquement). Chaque changement est tracé dans l'historique **et** écrit dans l'Outbox, dans la même transaction.

Réponse (contrat de `Documentation/Services/application-service.md`, lu par interview-service) :

```json
{ "id": 1, "offerId": 1, "studentId": "4", "cvId": 1, "companyId": 1,
  "lettreMotivation": "Très motivée", "dateCandidature": "2026-12-17T15:31:17",
  "statut": "PENDING", "raisonRetrait": null, "dateEntretien": null }
```

## Lancer en local

Ordre : PostgreSQL → (RabbitMQ) → (Keycloak) → `eureka-server` → `offer-service`, `cv-service` → `application-service`.

```bash
# 1. base
psql -U postgres -c "create database application_db"
# 2. RabbitMQ (ou l'installation Windows de l'atelier)
docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management
# 3. service : sans Keycloak (mode dev, identité par en-têtes)
set DB_PASSWORD=ton_mot_de_passe          # PowerShell : $env:DB_PASSWORD="..."
set SECURITY_ENABLED=false
mvn spring-boot:run
```

Dans IntelliJ : *Run configuration → Environment variables* : `DB_PASSWORD=...;SECURITY_ENABLED=false`.

**Mode dev (`SECURITY_ENABLED=false`)** : l'identité vient des en-têtes `X-User-Id`, `X-User-Roles` (`ETUDIANT`, `ENTREPRISE`, `ADMIN`) et `X-Company-Id`. Ce mode existe seulement pour tester sans Keycloak ; il est ignoré dès que la sécurité est active.

RabbitMQ arrêté ? Le service démarre quand même : les événements restent `PENDING` dans `outbox_event` et partent dès que RabbitMQ revient.

### Avec Keycloak

```bash
docker run -d --name keycloak -p 8180:8080 -e KC_BOOTSTRAP_ADMIN_USERNAME=admin -e KC_BOOTSTRAP_ADMIN_PASSWORD=admin \
  -v %cd%/keycloak:/opt/keycloak/data/import quay.io/keycloak/keycloak:26.3.1 start-dev --import-realm
```

Le fichier `keycloak/studhire-realm.json` crée le realm **studhire** :

| Utilisateur | Mot de passe | Rôle | Remarque |
|---|---|---|---|
| `ines` | `ines123` | ETUDIANT | |
| `recruteur` | `recruteur123` | ENTREPRISE | attribut `companyId=1` mis dans le token |
| `admin` | `admin123` | ADMIN | |

Clients : `studhire-frontend` (public, front React + Postman en *password*), `gateway` (confidentiel, secret `gateway-secret-dev`, *client credentials* comme dans l'atelier Gateway). Comptes de démonstration uniquement.

Puis lancer le service avec `SECURITY_ENABLED=true` (valeur par défaut) : sans token → **401**.

## Tests

```bash
mvn test     # 24 tests : scénarios 201/409/404/403/503, transitions, droits, Outbox, fallback, sécurité JWT
```

## Docker

```bash
mvn clean install
docker build -t application-service .
docker run -p 8085:8085 -e DB_URL=jdbc:postgresql://host.docker.internal:5432/application_db -e DB_PASSWORD=... application-service
```

`docker-compose.application.yml` contient le bloc à ajouter au compose commun. Dans Docker, le token doit être émis par la même URL Keycloak que celle configurée dans `KEYCLOAK_ISSUER_URI`.

## À communiquer à l'équipe

- **Gateway (Feriel)** :
  ```properties
  spring.cloud.gateway.routes[N].id=application-service
  spring.cloud.gateway.routes[N].uri=lb://APPLICATION-SERVICE
  spring.cloud.gateway.routes[N].predicates[0]=Path=/api/applications/**
  ```
- **interview-service (Feriel)** : la réponse respecte `dateCandidature` / `statut`. Pour `application.accepted`, écouter la file `interview-service.application-accepted` (déjà déclarée et liée par application-service). Pour prévenir application-service d'un entretien, publier sur l'exchange `studhire.events` avec la clé `interview.scheduled` un JSON `{ "interviewId", "applicationId", "dateHeure" }`. Si la sécurité est active, l'appel Feign `GET /api/applications/{id}` doit transmettre le token.
- **cv-service / Keycloak** : `studentId` est un nombre dans cv-service mais le `sub` Keycloak est un UUID. Décision d'équipe à prendre (attribut `studentId` dans le token, ou cv-service en `String`). Ce service compare les deux sous forme de texte, il marche dans les deux cas.
