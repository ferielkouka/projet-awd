# cv-service – Documentation technique

## 1. Responsabilité

Le microservice **cv-service** gère les **CV des étudiants** : création, consultation, modification, suppression, compétences et export PDF.

Un étudiant gère un ou plusieurs CV. application-service vérifie qu'un CV existe et appartient à l'étudiant avant d'enregistrer une candidature.

- **Bounded Context** : CV
- **Technologie** : Spring Boot 4.2 (Java 17)
- **Port** : 8082
- **Nom Eureka** : `CV-SERVICE`
- **Responsable** : Mohamed Aziz Maghraoui

## 2. Modèle de données

```mermaid
classDiagram
    class Cv {
        Long id
        String studentId
        String title
        String summary
        String education
        String experience
        String languages
        String fileUrl
        LocalDateTime createdAt
        LocalDateTime updatedAt
        +addSkill(CvSkill)
        +replaceSkills(List~CvSkill~)
    }
    class CvSkill {
        Long id
        String skillName
        SkillLevel level
    }
    class SkillLevel {
        <<enumeration>>
        BEGINNER
        INTERMEDIATE
        ADVANCED
        EXPERT
    }
    Cv "1" *-- "0..*" CvSkill : skills
    CvSkill --> SkillLevel
```

### Entité Cv

| Attribut | Type | Description |
|---|---|---|
| id | Long | Identifiant |
| studentId | String (64) | UUID Keycloak de l'étudiant (claim `sub` du token) |
| title | String (150) | Titre, unique par étudiant |
| summary | String (2000) | Résumé professionnel |
| education | String (4000) | Formation |
| experience | String (4000) | Expériences |
| languages | String (255) | Langues |
| fileUrl | String (500) | Lien facultatif vers un PDF stocké ailleurs |
| createdAt / updatedAt | LocalDateTime | Dates de création et de modification |
| skills | List\<CvSkill> | Compétences (50 maximum) |

### Entité CvSkill

| Attribut | Type | Description |
|---|---|---|
| id | Long | Identifiant |
| skillName | String (80) | Nom de la compétence |
| level | SkillLevel | BEGINNER / INTERMEDIATE / ADVANCED / EXPERT |

> `studentId` est un **simple identifiant**, pas une clé étrangère : les comptes appartiennent à Keycloak et à user-service (**Database-per-Service**).

## 3. Base de données

- **SGBD** : PostgreSQL
- **Base** : `cv_db` (privée, aucun autre service n'y accède)
- **Tables** : `cv`, `cv_skill` (`cv_skill.cv_id → cv.id`)
- **Contrainte** : unicité (`student_id`, `title`)
- **Justification** : données structurées, relation CV – compétences et contrainte d'unicité.

**Passage de `studentId` de Long à String** : au premier démarrage, Hibernate (`ddl-auto=update`) convertit la colonne `student_id` de `bigint` en `varchar(64)` et conserve les lignes. Les anciens CV gardent leur ancien identifiant (`"4"`), qui ne correspond à aucun compte Keycloak. Pour en rattacher un à un compte :

```sql
UPDATE cv SET student_id = '<UUID Keycloak>' WHERE id = 1;
```

## 4. API REST

Base URL (via API Gateway) : `http://localhost:8080/api/cvs`

| Méthode | URI | Body | Accès | Succès | Erreurs |
|---|---|---|---|---|---|
| POST | `/api/cvs` | CvRequest | ETUDIANT, ADMIN | 201 Created | 400, 401, 403, 409 |
| GET | `/api/cvs` | – | ETUDIANT (ses CV), ENTREPRISE, ADMIN | 200 OK | 401, 403 |
| GET | `/api/cvs/{id}` | – | ETUDIANT (son CV), ENTREPRISE, ADMIN | 200 OK | 400, 401, 403, 404 |
| GET | `/api/cvs/student/{studentId}` | – | ETUDIANT (lui-même), ENTREPRISE, ADMIN | 200 OK | 401, 403 |
| GET | `/api/cvs/{id}/download` | – | ETUDIANT (son CV), ENTREPRISE, ADMIN | 200 OK (PDF) | 401, 403, 404 |
| PUT | `/api/cvs/{id}` | CvUpdateRequest | ETUDIANT (son CV), ADMIN | 200 OK | 400, 401, 403, 404, 409 |
| PATCH | `/api/cvs/{id}` | CvPatchRequest | ETUDIANT (son CV), ADMIN | 200 OK | 400, 401, 403, 404, 409 |
| DELETE | `/api/cvs/{id}` | – | ETUDIANT (son CV), ADMIN | 204 No Content | 401, 403, 404 |

`GET /api/cvs` accepte un filtre facultatif `?studentId={uuid}`.

### Codes d'erreur

Toutes les erreurs suivent le format **Problem Details** (RFC 9457, `application/problem+json`).

| Code | Cas |
|---|---|
| 400 Bad Request | Titre vide, champ trop long, niveau inconnu, JSON mal formé, `studentId` mal formé, ou absent pour un ADMIN |
| 401 Unauthorized | Token absent, expiré ou mal signé |
| 403 Forbidden | Rôle insuffisant, ou CV d'un autre étudiant |
| 404 Not Found | CV introuvable |
| 409 Conflict | L'étudiant possède déjà un CV avec ce titre |
| 500 Internal Server Error | Échec de génération du PDF ou erreur inattendue |

### Exemples

```json
// POST /api/cvs  (CvRequest) — header Authorization: Bearer <token ETUDIANT>
{
  "title": "CV Data Scientist",
  "summary": "Étudiant ingénieur passionné par la data",
  "education": "ESPRIT - Cycle ingénieur",
  "experience": "Stage BI - 4 mois",
  "languages": "Français, Arabe, Anglais",
  "skills": [ { "skillName": "Python", "level": "ADVANCED" } ]
}

// 201 Created  (CvResponse) — header Location: /api/cvs/2
{
  "id": 2,
  "studentId": "4d2441b7-2427-4002-9682-ef413c9978e7",
  "title": "CV Data Scientist",
  "summary": "Étudiant ingénieur passionné par la data",
  "education": "ESPRIT - Cycle ingénieur",
  "experience": "Stage BI - 4 mois",
  "languages": "Français, Arabe, Anglais",
  "fileUrl": null,
  "skills": [ { "skillName": "Python", "level": "ADVANCED" } ],
  "createdAt": "2026-12-26T12:12:15",
  "updatedAt": "2026-12-26T12:12:15"
}
```

### Règles métier

- Le propriétaire d'un CV est l'étudiant du **token** (claim `sub`). `studentId` est facultatif dans le body ; s'il désigne quelqu'un d'autre : 403. Un ADMIN doit le préciser.
- `studentId` n'est jamais modifiable après la création.
- Un étudiant ne peut pas avoir deux CV de même titre (majuscules ignorées).
- **PUT** remplace tout (un champ omis est vidé) ; **PATCH** ne modifie que les champs envoyés. Si `skills` est fourni, il remplace toute la liste.

### Documentation Swagger

Générée avec `springdoc-openapi` : `http://localhost:8082/swagger-ui.html`

## 5. Interactions avec les autres microservices

| Sens | Service | Mode | Données échangées | Justification |
|---|---|---|---|---|
| Appelé par | application-service | **Synchrone** (OpenFeign, via Eureka) | `GET /api/cvs/{id}` → id, studentId, title | Vérifier que le CV appartient à l'étudiant avant d'accepter la candidature |
| Appelé par | ai-service | **Synchrone** (REST, via Eureka) | `GET /api/cvs`, `/{id}`, `/student/{id}` | Lire les compétences pour calculer le score |
| Appelé par | Frontend (via API Gateway) | Synchrone (REST) | CV | Choix du CV pour postuler |
| Publie vers | RabbitMQ | **Asynchrone** | `cv.created`, `cv.updated`, `cv.deleted` | Annoncer un fait sans attendre de réponse |

**Token relay obligatoire** : cv-service étant sécurisé, l'appelant doit transmettre l'en-tête `Authorization` reçu. ai-service le fait déjà. application-service a besoin d'un `RequestInterceptor` Feign (`FeignTokenRelayConfig`, comme dans interview-service) ; sinon cv-service répond 401 et la candidature échoue en 503.

### Communication asynchrone (RabbitMQ)

| Événement (clé de routage) | Exchange | Déclencheur |
|---|---|---|
| `cv.created` | `studhire.events` (topic, durable) | `POST /api/cvs` |
| `cv.updated` | `studhire.events` | `PUT` ou `PATCH /api/cvs/{id}` |
| `cv.deleted` | `studhire.events` | `DELETE /api/cvs/{id}` |

- Envoyé **après le commit** (`@TransactionalEventListener(AFTER_COMMIT)`).
- Le message ne contient pas le contenu du CV (données personnelles) :

```json
{
  "eventType": "cv.created",
  "cvId": 2,
  "studentId": "4d2441b7-2427-4002-9682-ef413c9978e7",
  "title": "CV Data Scientist",
  "occurredAt": "2026-12-26T12:12:15"
}
```

- **Aucun service ne consomme encore ces événements.** Usage prévu : ai-service pourrait écouter `cv.*` pour recalculer ses recommandations.

### Cas de panne

- **RabbitMQ indisponible** : l'opération réussit quand même ; l'événement est perdu et un avertissement est journalisé.
- **cv-service arrêté** : application-service répond 503 grâce à son circuit breaker.
- **Moteur PDF en panne** : `/actuator/health` passe DOWN et Eureka retire l'instance.

## 6. Sécurité (Keycloak)

Resource Server OAuth2, realm commun `studhire` (`Backend/application-service/keycloak/studhire-realm.json`). Les rôles sont lus dans le claim `realm_access.roles` (`KeycloakRoleConverter`).

| Rôle | Droits |
|---|---|
| Anonyme | Aucun accès aux CV |
| ETUDIANT | Tout sur **ses** CV |
| ENTREPRISE | Consulter et télécharger les CV |
| ADMIN | Tout, plus `/actuator/metrics` |

- Deux niveaux : `SecurityConfig` contrôle le token et le rôle, `CvAccessGuard` contrôle le propriétaire.
- Swagger, `/actuator/health` et `/actuator/info` sont publics. Dans Swagger : bouton **Authorize**, coller le token.
- `SECURITY_ENABLED=false` : mode développement sans Keycloak (toutes les requêtes acceptées, `studentId` obligatoire dans le body).
- **Limite connue** : un recruteur peut lire tous les CV, pas seulement ceux des candidats à ses offres. Cette règle demanderait un appel à application-service, et ai-service utilise la liste complète pour proposer des candidats.

## 7. Tests

```bash
cd Backend/cv-service
mvnw test
```

24 tests, sans PostgreSQL, Eureka, Keycloak ni RabbitMQ (base H2 en mémoire) :

| Classe | Ce qui est testé |
|---|---|
| `CvApiSecurityTest` | 401 sans token ou token invalide, 403 par rôle et par propriétaire, CRUD complet, PDF, événements, RabbitMQ en panne |
| `CvDevModeTest` | Mode `SECURITY_ENABLED=false` |
| `CvServiceTest` | Règles métier : création, doublon 409, PATCH partiel, 404 |
| `PdfServiceTest` | Génération du PDF |
| `CvServiceApplicationTests` | Démarrage du contexte Spring |

**Postman** : `Backend/cv-service/postman/cv-service.postman_collection.json` (24 requêtes). Lancer toute la collection dans l'ordre : les tokens sont récupérés automatiquement.

## 8. Configuration et architecture

### Dépendances

Spring Web MVC, Validation, Spring Data JPA, PostgreSQL Driver, Spring Security, OAuth2 Resource Server, Spring AMQP (`spring-boot-starter-rabbitmq`), Eureka Discovery Client, Actuator, springdoc-openapi, OpenPDF. Tests : H2, spring-security-test.

### Variables d'environnement

| Variable | Valeur par défaut |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/cv_db` |
| `DB_USERNAME` / `DB_PASSWORD` | `postgres` / vide |
| `EUREKA_URL` | `http://localhost:8761/eureka` |
| `RABBITMQ_HOST` / `RABBITMQ_PORT` | `localhost` / `5672` |
| `RABBITMQ_USERNAME` / `RABBITMQ_PASSWORD` | `guest` / `guest` |
| `KEYCLOAK_ISSUER_URI` | `http://localhost:8180/realms/studhire` |
| `SECURITY_ENABLED` | `true` |

### Docker

```bash
cd Backend/cv-service
mvnw clean install
docker build -t cv-service .
```

Toute l'application, depuis la racine du dépôt, une fois les `.jar` générés :

```bash
docker compose up -d --build
```

### Route dans l'API Gateway

```properties
spring.cloud.gateway.routes[N].id=cv-service
spring.cloud.gateway.routes[N].uri=lb://CV-SERVICE
spring.cloud.gateway.routes[N].predicates[0]=Path=/api/cvs/**
```

### Structure du projet

```
Backend/cv-service/
├── Dockerfile, .dockerignore
├── postman/           collection de tests
└── src/main/java/.../cvservice/
    ├── entity/        Cv, CvSkill, SkillLevel
    ├── repository/    CvRepository
    ├── service/       CvService, PdfService
    ├── controller/    CvController
    ├── dto/           CvRequest, CvUpdateRequest, CvPatchRequest, CvResponse, SkillDto
    ├── mapper/        CvMapper
    ├── security/      CvAccessGuard, KeycloakRoleConverter, SecurityProblemHandler
    ├── messaging/     RabbitMQConfig, CvEvent, CvEventPublisher
    ├── health/        PdfEngineHealthIndicator
    ├── config/        SecurityConfig, OpenApiConfig
    └── exception/     GlobalExceptionHandler et exceptions métier
```
