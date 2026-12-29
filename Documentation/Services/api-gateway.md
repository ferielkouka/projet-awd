# api-gateway

Point d'entrée unique de StudHire (port **8080**). Le front et les clients appellent `http://localhost:8080/api/...`
au lieu de connaître le port de chaque microservice.

## Technologies

Spring Boot 3.5 · Spring Cloud Gateway (WebFlux, réactif) · Eureka Client · Actuator · springdoc-openapi (Swagger UI)

## Fonctionnement

1. La Gateway s'inscrit dans Eureka sous le nom `API-GATEWAY`.
2. Pour chaque requête, elle choisit la route selon le chemin, puis demande à Eureka l'adresse d'une instance
   du service (`lb://NOM-DU-SERVICE`, load balancing côté client).
3. Le chemin est transmis tel quel (pas de `StripPrefix`) : chaque service expose déjà ses endpoints sous `/api/...`.
4. Le header `Authorization: Bearer <token Keycloak>` est transmis sans modification. **Chaque service valide le JWT
   lui-même** (resource server) : la Gateway ne fait pas de contrôle de sécurité.

## Routes

| Chemin | Service (Eureka) |
|---|---|
| `/api/users/**` | USER-SERVICE (8081) |
| `/api/cvs/**` | CV-SERVICE (8082) |
| `/api/companies/**` | COMPANY-SERVICE (8083) |
| `/api/offers/**` | OFFER-SERVICE (8084) |
| `/api/applications/**` | APPLICATION-SERVICE (8085) |
| `/api/interviews/**` | INTERVIEW-SERVICE (8086) |
| `/api/ai/**` | AI-SERVICE (8087, FastAPI) |

Chemin inconnu → 404. Service arrêté → 503.

## CORS

CORS global autorisé pour le front `http://localhost:5173` (variable `FRONT_URL`), méthodes GET/POST/PUT/PATCH/DELETE/OPTIONS.
Le filtre `DedupeResponseHeader` évite les doublons quand un service renvoie déjà ses propres headers CORS.

## Swagger regroupé

Un seul Swagger pour les 7 services : **`http://localhost:8080/swagger-ui.html`**, liste « Select a definition »
en haut à droite pour choisir le service.

- La Gateway relaie la spec de chaque service : `/<service>/v3/api-docs` → `lb://<SERVICE>/v3/api-docs`
  (ex. `/interview-service/v3/api-docs`), routes déclarées dans `swagger/SwaggerDocsRoutes.java`.
- Au passage, la spec est corrigée **dans la Gateway seulement** (les services ne changent pas) :
  - `servers` = `http://localhost:8080` (variable `GATEWAY_PUBLIC_URL`), donc « Try it out » passe par la Gateway ;
  - si un service ne déclare pas de schéma de sécurité (company-service, ai-service), un schéma Bearer JWT est ajouté.
- « Authorize » : coller le token Keycloak (sans `Bearer `), il est gardé quand on change de service (`persist-authorization`).

## Configuration

| Variable | Défaut |
|---|---|
| `EUREKA_URL` | `http://localhost:8761/eureka` |
| `FRONT_URL` | `http://localhost:5173` |
| `GATEWAY_PUBLIC_URL` | `http://localhost:8080` (URL mise dans les specs Swagger) |

Routes visibles sur `http://localhost:8080/actuator/gateway/routes`. Les logs `ReactiveLoadBalancerClientFilter`
(niveau TRACE) montrent l'instance choisie à chaque requête.

## Lancement

```bash
cd Backend/api-gateway
mvn clean package -DskipTests
docker compose up -d --build api-gateway
```

Front : `GATEWAY_URL=http://localhost:8080` dans `Frontend/application-ui/.env.local`, puis `npm run dev`.

## Tests réalisés (Docker, 27/12/2026)

| Requête via 8080 | Résultat |
|---|---|
| `GET /api/offers` (avec ou sans token, lecture publique) | 200 |
| `GET /api/interviews`, `/api/cvs`, `/api/users/me`, `/api/applications`, `/api/ai/...` sans token | 401 |
| `GET /api/interviews` (recruteur) | 200 |
| `GET /api/ai/recommendations/student/{uuid ines}` | 200 |
| `GET /api/cvs`, `GET /api/users/me` (ines) | 200 |
| `GET /api/companies` (admin), `GET /api/applications` (admin) | 200 |
| Pré-requête CORS `OPTIONS` depuis `http://localhost:5173` | 200 + headers CORS |
| Front React (offres, recommandations IA, entretiens) via la Gateway | OK |

Swagger regroupé (29/12/2026) : la liste montre les 7 services ; specs servies avec `servers = http://localhost:8080` ;
avec un token recruteur, `GET /api/offers` 200 et `GET /api/interviews` 200 depuis le Swagger de la Gateway
(capture `11-swagger-gateway.png`).
