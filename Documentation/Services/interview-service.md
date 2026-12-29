# interview-service – Documentation technique

## 1. Responsabilité

Le microservice **interview-service** gère la **planification des entretiens** après une candidature acceptée, leur **suivi** (statut) et le **feedback** de l'entreprise après l'entretien.

Il ne réalise pas l'entretien lui-même (pas de visioconférence) : il enregistre la date, le type (présentiel / en ligne), le lieu ou le lien de visio, puis le résultat.

- **Bounded Context** : Entretien
- **Technologie** : Spring Boot
- **Port** : 8086
- **Nom Eureka** : `INTERVIEW-SERVICE`

## 2. Modèle de données

![Diagramme de classe](../Diagrams/diagramme_classe_interview.png)

### Entités

**Interview**

| Attribut | Type | Description |
|---|---|---|
| id | Long | Identifiant |
| applicationId | Long | Référence de la candidature (application-service) |
| studentId | String | Identifiant de l'étudiant (Keycloak, UUID) |
| companyId | Long | Référence de l'entreprise (company-service) |
| dateHeure | LocalDateTime | Date et heure de l'entretien |
| type | InterviewType | PRESENTIEL / EN_LIGNE |
| lieu | String | Adresse (si présentiel) |
| lienVisio | String | Lien Meet/Teams/Zoom (si en ligne) |
| statut | InterviewStatus | PLANIFIE / REALISE / ANNULE |
| dateCreation | LocalDateTime | Date de création |

**Feedback**

| Attribut | Type | Description |
|---|---|---|
| id | Long | Identifiant |
| note | Integer {1..5} | Note de 1 à 5 |
| commentaire | String | Commentaire de l'entreprise |
| decision | Decision | RETENU / NON_RETENU |
| dateCreation | LocalDateTime | Date de création |

**Relation** : `Interview` 1 —— 0..1 `Feedback` (composition, `@OneToOne`).

**Enums** : `InterviewType`, `InterviewStatus`, `Decision`.

> `applicationId`, `studentId` et `companyId` sont de **simples identifiants**, pas des relations JPA ni des clés étrangères : ces données appartiennent à d'autres microservices (**Database-per-Service**). La cohérence est vérifiée par appel API, pas par la base.

## 3. Base de données

- **SGBD** : PostgreSQL
- **Base** : `interview_db` (privée, aucun autre service n'y accède)
- **Tables** : `interview`, `feedback` (`feedback.interview_id → interview.id`)
- **Justification** : données structurées et relationnelles (dates, statuts, relation Interview–Feedback), besoin de cohérence transactionnelle locale.

## 4. API REST

Base URL (via API Gateway) : `http://localhost:8080/api/interviews`

### Ressource Interview

| Méthode | URI | Body | Succès | Erreurs |
|---|---|---|---|---|
| POST | `/api/interviews` | InterviewRequest | 201 Created | 400, 404, 409, 502, 503 |
| GET | `/api/interviews` | – | 200 OK | – |
| GET | `/api/interviews/{id}` | – | 200 OK | 404 |
| GET | `/api/interviews/application/{applicationId}` | – | 200 OK | – |
| GET | `/api/interviews/student/{studentId}` | – | 200 OK | – |
| PUT | `/api/interviews/{id}` | InterviewRequest | 200 OK | 400, 404, 409 |
| PATCH | `/api/interviews/{id}/status` | `{ "statut": "REALISE" }` | 200 OK | 400, 404, 409 |
| DELETE | `/api/interviews/{id}` | – | 204 No Content | 404 |

### Sous-ressource Feedback

| Méthode | URI | Body | Succès | Erreurs |
|---|---|---|---|---|
| POST | `/api/interviews/{id}/feedback` | FeedbackRequest | 201 Created | 400, 404, 409 |
| GET | `/api/interviews/{id}/feedback` | – | 200 OK | 404 |

### Codes d'erreur

| Code | Cas |
|---|---|
| 400 Bad Request | Données invalides (champ obligatoire manquant, date passée, note hors 1..5) |
| 401 Unauthorized | Token absent, expiré ou mal signé |
| 403 Forbidden | Token valide mais rôle insuffisant, ou entretien d'un autre étudiant |
| 404 Not Found | Entretien ou candidature introuvable |
| 409 Conflict | Règle métier non respectée : candidature non acceptée, lieu / lien manquant, transition interdite, entretien non réalisé, feedback déjà existant |
| 502 Bad Gateway | Réponse d'application-service illisible |
| 503 Service Unavailable | application-service indisponible |

### Exemples

```json
// POST /api/interviews  (InterviewRequest)
{
  "applicationId": 12,
  "dateHeure": "2026-11-20T10:00:00",
  "type": "EN_LIGNE",
  "lienVisio": "https://meet.google.com/abc-xyz"
}

// 201 Created  (InterviewResponse)
{
  "id": 5,
  "applicationId": 12,
  "studentId": "a1b2c3d4-...",
  "companyId": 3,
  "dateHeure": "2026-11-20T10:00:00",
  "type": "EN_LIGNE",
  "lienVisio": "https://meet.google.com/abc-xyz",
  "statut": "PLANIFIE"
}

// POST /api/interviews/5/feedback  (FeedbackRequest)
{
  "note": 4,
  "commentaire": "Bon niveau technique",
  "decision": "RETENU"
}
```

### Règles métier

- Un entretien est créé **uniquement si la candidature est ACCEPTÉE** (vérification par OpenFeign). `studentId` et `companyId` sont repris de la réponse s'ils ne sont pas fournis.
- `lieu` est obligatoire si `type = PRESENTIEL`, `lienVisio` est obligatoire si `type = EN_LIGNE`.
- En modification, la candidature ne peut pas changer (409) ; `studentId` et `companyId` absents de la requête gardent leur valeur.
- Transitions de statut : `PLANIFIE → REALISE` ou `PLANIFIE → ANNULE` (pas de retour en arrière).
- Un feedback n'est possible que si `statut = REALISE`, et un seul par entretien.

### Documentation Swagger

Générée automatiquement avec `springdoc-openapi` : `http://localhost:8086/swagger-ui.html`

## 5. Interactions avec les autres microservices

| Sens | Service | Mode | Données échangées | Justification |
|---|---|---|---|---|
| Appelle | application-service | **Synchrone** (OpenFeign, REST) | `GET /api/applications/{id}` → id, statut, studentId, companyId | Besoin de la réponse avant de créer l'entretien |
| Consomme | application-service | **Asynchrone** (RabbitMQ) | événement `application.accepted` (applicationId, studentId, companyId) | Être informé qu'une candidature peut donner lieu à un entretien |
| Publie | application-service | **Asynchrone** (RabbitMQ) | événement `interview.scheduled` (interviewId, applicationId, dateHeure) | Annoncer un fait sans attendre de réponse ; application-service enregistre la date d'entretien sur la candidature (`dateEntretien`) |
| Appelé par | Frontend (via API Gateway) | Synchrone (REST) | Interview, Feedback | Consultation et gestion des entretiens |

Règle appliquée : **synchrone** si l'appelant a besoin de la réponse pour continuer, **asynchrone** pour annoncer un fait.

### Contrat RabbitMQ (commun avec application-service)

Exchange *topic* durable : `studhire.events` (clé de routage = type d'événement).

| Événement (clé) | Sens | File |
|---|---|---|
| `application.accepted` | application-service → interview-service | `interview-service.application-accepted` |
| `interview.scheduled` | interview-service → application-service | `application-service.interview-scheduled` |

```json
// interview.scheduled
{ "interviewId": 5, "applicationId": 12, "dateHeure": "2027-01-10T10:00" }
```

### Cas de panne

- **application-service indisponible** : le service répond **503** (« Service candidatures indisponible, réessayez plus tard ») et l'entretien n'est pas créé.
- **application-service arrêté, RabbitMQ actif** : le message `interview.scheduled` attend dans la file et est traité au redémarrage.
- **RabbitMQ indisponible** : l'entretien est enregistré, mais l'événement n'est pas envoyé (seulement journalisé).

### Circuit breaker (Resilience4j)

L'appel OpenFeign vers application-service est protégé par un circuit breaker :

| État | Comportement |
|---|---|
| CLOSED (fermé) | Tout va bien, les appels passent. |
| OPEN (ouvert) | Au moins 50 % d'échecs sur les 10 derniers appels (4 appels minimum) : réponse 503 immédiate, sans appeler application-service, pendant 10 s. |
| HALF_OPEN (semi-ouvert) | 2 appels d'essai : s'ils réussissent le circuit se referme, sinon il se rouvre. |

- Échecs comptés : service arrêté, timeout (connexion 2 s, lecture 5 s), erreur 5xx. Une réponse 4xx (ex. 404) n'est pas une panne et n'ouvre pas le circuit.
- Plan B : `ApplicationClientFallbackFactory`. Réglages : `resilience4j.circuitbreaker.configs.default.*` dans `application.properties`.
- État visible sur `/actuator/circuitbreakers` (token requis).

## 6. Sécurité (Keycloak)

Resource Server OAuth2, realm commun `studhire` (`Backend/application-service/keycloak/studhire-realm.json`). Les rôles sont lus dans le claim `realm_access.roles`.

| Rôle | Droits |
|---|---|
| ENTREPRISE | Créer, modifier, annuler, supprimer un entretien, ajouter le feedback, tout consulter |
| ETUDIANT | Consulter ses propres entretiens et leur feedback (`studentId` = `sub` du token) |
| ADMIN | Tout |

- Swagger et `/actuator/health` restent publics. Dans Swagger : bouton **Authorize**, coller le token.
- Le token reçu est transmis à application-service lors de l'appel OpenFeign (*token relay*).
- `SECURITY_ENABLED=false` : mode développement sans Keycloak.
- Limite connue : un recruteur n'est pas encore restreint aux entretiens de sa propre entreprise.

## 7. Configuration et architecture

### Dépendances

Spring Web, Spring Data JPA, PostgreSQL Driver, Eureka Discovery Client, Config Client, OpenFeign, Spring AMQP (RabbitMQ), Spring Security, OAuth2 Resource Server, Validation, Lombok, `springdoc-openapi-starter-webmvc-ui`.

### Variables d'environnement

| Variable | Valeur par défaut |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/interview_db` |
| `DB_USERNAME` / `DB_PASSWORD` | `postgres` / mot de passe local |
| `EUREKA_URL` | `http://localhost:8761/eureka` |
| `RABBITMQ_HOST` / `RABBITMQ_PORT` | `localhost` / `5672` |
| `KEYCLOAK_ISSUER_URI` | `http://localhost:8180/realms/studhire` |
| `SECURITY_ENABLED` | `true` |

### Docker

```bash
cd Backend/interview-service
mvn clean install
docker build -t interview-service .
```

Toute l'application (PostgreSQL, RabbitMQ, Keycloak, Eureka et les microservices), depuis la racine du dépôt, une fois les `.jar` générés :

```bash
docker compose up -d --build
```

### Route dans l'API Gateway

```properties
spring.cloud.gateway.routes[0].id=interview-service
spring.cloud.gateway.routes[0].uri=lb://INTERVIEW-SERVICE
spring.cloud.gateway.routes[0].predicates[0]=Path=/api/interviews/**
```

### Structure du projet

```
Backend/interview-service/
└── src/main/java/.../interviewservice/
    ├── entity/        Interview, Feedback, enums
    ├── repository/    InterviewRepository, FeedbackRepository
    ├── service/       InterviewService, FeedbackService
    ├── controller/    InterviewController
    ├── client/        ApplicationClient (OpenFeign), ApplicationDto
    ├── messaging/     publisher / listener RabbitMQ
    ├── dto/           InterviewRequest/Response, StatusRequest, FeedbackRequest/Response
    ├── config/        SecurityConfig, KeycloakRoleConverter, FeignTokenRelayConfig, RabbitMQConfig, OpenApiConfig
    └── exception/     GlobalExceptionHandler, ResourceNotFoundException
```
