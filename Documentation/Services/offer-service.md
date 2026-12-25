# offer-service – Documentation technique

## 1. Responsabilité

Le microservice **offer-service** gère la **publication** et la **recherche** des offres de stage et d'emploi.

Une entreprise publie une offre, la modifie, la clôture ou la supprime. Les étudiants consultent et filtrent les offres visibles. application-service vérifie qu'une offre est ouverte avant d'enregistrer une candidature.

- **Bounded Context** : Offre
- **Technologie** : Spring Boot 4 (Java 17)
- **Port** : 8084
- **Nom Eureka** : `OFFER-SERVICE`
- **Responsable** : Mohamed Yassine Soukeh

## 2. Modèle de données

### Entité Offer

| Attribut | Type | Description |
|---|---|---|
| id | Long | Identifiant |
| companyId | Long | Référence de l'entreprise (company-service) |
| title | String (150) | Titre de l'offre |
| description | String (4000) | Description |
| type | OfferType | INTERNSHIP / JOB |
| domain | String | Domaine (Data Science, DevOps…) |
| location | String | Ville |
| requiredSkills | List\<String> | Compétences demandées (`@ElementCollection`) |
| educationLevel | String | Niveau d'études (Bac+3, Bac+5…) |
| salary | Double | Rémunération (≥ 0) |
| publicationDate | LocalDate | Date de publication (date du jour à la création) |
| deadline | LocalDate | Date limite de candidature |
| status | OfferStatus | ACTIVE / CLOSED / ARCHIVED |

**Enums** : `OfferType`, `OfferStatus`.

> `companyId` est un **simple identifiant**, pas une relation JPA ni une clé étrangère : les entreprises appartiennent à company-service (**Database-per-Service**).

## 3. Base de données

- **SGBD** : PostgreSQL
- **Base** : `offer_db` (privée, aucun autre service n'y accède)
- **Tables** : `offers`, `offer_required_skills` (`offer_required_skills.offer_id → offers.id`)
- **Justification** : données structurées (dates, statuts, montants), recherche multicritère avec des requêtes dynamiques (JPA Specifications).
- Des offres de démonstration sont insérées au premier lancement si la table est vide (`OFFER_SEED_ENABLED=true`).

## 4. API REST

Base URL (via API Gateway) : `http://localhost:8080/api/offers`

| Méthode | URI | Body | Accès | Succès | Erreurs |
|---|---|---|---|---|---|
| GET | `/api/offers` | – | Public | 200 OK | – |
| GET | `/api/offers/{id}` | – | Public | 200 OK | 404 |
| GET | `/api/offers/search` | – | Public | 200 OK | 400 |
| GET | `/api/offers/company/{companyId}` | – | Public | 200 OK | – |
| POST | `/api/offers` | OfferRequest | ENTREPRISE, ADMIN | 201 Created | 400, 401, 403 |
| PUT | `/api/offers/{id}` | OfferRequest | ENTREPRISE, ADMIN | 200 OK | 400, 401, 403, 404 |
| PUT | `/api/offers/{id}/close` | – | ENTREPRISE, ADMIN | 200 OK | 401, 403, 404 |
| DELETE | `/api/offers/{id}` | – | ENTREPRISE, ADMIN | 204 No Content | 401, 403, 404 |

Filtres de `/api/offers/search` (tous optionnels) : `type`, `domain`, `location`, `skill`, `educationLevel`, `keyword` (titre ou description).

### Codes d'erreur

| Code | Cas |
|---|---|
| 400 Bad Request | Données invalides (titre vide, salaire négatif, date limite passée, JSON mal formé, type inconnu) |
| 401 Unauthorized | Écriture sans token, ou token expiré / mal signé |
| 403 Forbidden | Token valide mais rôle insuffisant (ETUDIANT), ou modification d'une offre d'une autre entreprise |
| 404 Not Found | Offre introuvable |

### Exemples

```json
// POST /api/offers  (OfferRequest) — header Authorization: Bearer <token ENTREPRISE>
{
  "companyId": 1,
  "title": "Stage Data Scientist",
  "description": "Stage de 6 mois sur des projets de machine learning.",
  "type": "INTERNSHIP",
  "domain": "Data Science",
  "location": "Tunis",
  "requiredSkills": ["Python", "SQL", "Machine Learning"],
  "educationLevel": "Bac+5",
  "salary": 1200.0,
  "deadline": "2027-03-31"
}

// 201 Created  (OfferResponse)
{
  "id": 5,
  "companyId": 1,
  "title": "Stage Data Scientist",
  "type": "INTERNSHIP",
  "requiredSkills": ["Python", "SQL", "Machine Learning"],
  "publicationDate": "2026-12-20",
  "deadline": "2027-03-31",
  "status": "ACTIVE"
}
```

### Règles métier

- Une offre créée est **ACTIVE** et sa date de publication est la date du jour.
- Les listes publiques (`GET /api/offers`, `/search`) ne montrent que les offres **ACTIVE** dont la date limite n'est pas dépassée. `/company/{companyId}` montre toutes les offres de l'entreprise (tous statuts).
- Une offre ne peut être modifiée qu'avec le même `companyId` que celui de l'offre (sinon 403).
- Clôturer une offre la passe en **CLOSED** : elle n'apparaît plus dans les listes publiques.

### Documentation Swagger

Générée automatiquement avec `springdoc-openapi` : `http://localhost:8084/swagger-ui.html`

## 5. Interactions avec les autres microservices

| Sens | Service | Mode | Données échangées | Justification |
|---|---|---|---|---|
| Appelé par | application-service | **Synchrone** (OpenFeign, REST, via Eureka) | `GET /api/offers/{id}` → offre, statut, date limite | application-service a besoin de la réponse pour savoir si l'offre est ouverte avant d'accepter une candidature |
| Appelé par | Frontend (via API Gateway) | Synchrone (REST) | Offer | Consultation, recherche et gestion des offres |
| Publie vers | ai-service | **Asynchrone** (RabbitMQ) | événement `offer.published` | ai-service n'a pas besoin de répondre : il efface ses recommandations et les recalcule au prochain appel. offer-service ne dépend pas de sa disponibilité |
| Référence | company-service | – | `companyId` (identifiant seulement) | Pas d'appel : simple identifiant |

Les GET étant publics, l'appel OpenFeign d'application-service fonctionne sans token.

### Communication asynchrone (RabbitMQ)

| Événement (clé de routage) | Exchange | Sens | File du consommateur |
|---|---|---|---|
| `offer.published` | `studhire.events` (topic, durable) | offer-service → ai-service | `ai-service.offer-published` |

- Publié à chaque **création** d'offre (`POST /api/offers`). Une modification ne republie pas l'offre.
- Envoyé **après le commit** (`@TransactionalEventListener(AFTER_COMMIT)`) : si l'enregistrement échoue, aucun événement ne part.
- Message JSON :

```json
{
  "eventType": "offer.published",
  "offerId": 5,
  "companyId": 1,
  "title": "Stage Data Scientist",
  "type": "INTERNSHIP",
  "domain": "Data Science",
  "location": "Tunis",
  "requiredSkills": ["Python", "SQL", "Machine Learning"],
  "deadline": "2027-03-31",
  "occurredAt": "2026-12-25T19:30:00"
}
```

### Cas de panne

- **RabbitMQ indisponible** : l'offre est quand même créée (201) ; l'événement n'est pas envoyé, l'erreur est journalisée.
- **ai-service arrêté, RabbitMQ actif** : le message attend dans la file `ai-service.offer-published` et est traité au redémarrage d'ai-service.

Vérification : interface RabbitMQ http://localhost:15673 (guest / guest) → *Exchanges* → `studhire.events`, ou *Queues* → `ai-service.offer-published`.

## 6. Sécurité (Keycloak)

Resource Server OAuth2, realm commun `studhire` (`Backend/application-service/keycloak/studhire-realm.json`). Les rôles sont lus dans le claim `realm_access.roles` (`KeycloakRoleConverter`).

| Rôle | Droits |
|---|---|
| Anonyme / ETUDIANT | Consulter, rechercher les offres |
| ENTREPRISE | Publier, modifier, clôturer, supprimer une offre, et tout consulter |
| ADMIN | Tout |

- Sans token sur une écriture : **401**. Token valide avec un autre rôle : **403**.
- Swagger reste public. Dans Swagger : bouton **Authorize**, coller le token.
- `SECURITY_ENABLED=false` : mode développement sans Keycloak (toutes les requêtes acceptées).
- Limite connue : le `companyId` de l'offre n'est pas encore comparé à l'entreprise du recruteur connecté (il faudra company-service).

## 7. Tests

Les tests tournent sans PostgreSQL, Eureka, Keycloak ni RabbitMQ (base H2 en mémoire, `src/test/resources/application.properties`) :

```bash
cd Backend/offer-service
mvnw test
```

| Classe | Ce qui est testé |
|---|---|
| `SecurityTests` | GET publics, 401 sans token ou token invalide, 403 pour ETUDIANT, CRUD complet avec ENTREPRISE / ADMIN, 400 sur données invalides, envoi de `offer.published` à la création |
| `OfferServiceTests` | Règles métier : création ACTIVE, nettoyage des champs, 403 si autre entreprise, clôture, 404, événement publié à la création (et pas à la modification) |
| `OfferEventPublisherTests` | Envoi sur `studhire.events` / `offer.published` ; pas d'erreur si RabbitMQ est indisponible |
| `KeycloakRoleConverterTests` | Conversion de `realm_access.roles` en `ROLE_xxx` |
| `OfferServiceApplicationTests` | Démarrage du contexte Spring |

## 8. Configuration et architecture

### Dépendances

Spring Web MVC, Spring Data JPA, PostgreSQL Driver, Eureka Discovery Client, Spring AMQP (RabbitMQ), Spring Security, OAuth2 Resource Server, Validation, Lombok, `springdoc-openapi-starter-webmvc-ui`. Tests : H2, spring-security-test.

### Variables d'environnement

| Variable | Valeur par défaut |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/offer_db` |
| `DB_USERNAME` / `DB_PASSWORD` | `postgres` / vide |
| `EUREKA_URL` | `http://localhost:8761/eureka` |
| `RABBITMQ_HOST` / `RABBITMQ_PORT` | `localhost` / `5672` |
| `RABBITMQ_USERNAME` / `RABBITMQ_PASSWORD` | `guest` / `guest` |
| `KEYCLOAK_ISSUER_URI` | `http://localhost:8180/realms/studhire` |
| `SECURITY_ENABLED` | `true` |
| `OFFER_SEED_ENABLED` | `true` |

### Docker

```bash
cd Backend/offer-service
mvnw clean install
docker build -t offer-service .
```

Toute l'application, depuis la racine du dépôt, une fois les `.jar` générés :

```bash
docker compose up -d --build
```

### Route dans l'API Gateway

```properties
spring.cloud.gateway.routes[1].id=offer-service
spring.cloud.gateway.routes[1].uri=lb://OFFER-SERVICE
spring.cloud.gateway.routes[1].predicates[0]=Path=/api/offers/**
```

### Structure du projet

```
Backend/offer-service/
├── Dockerfile, .dockerignore
└── src/main/java/.../offerservice/
    ├── entity/        Offer, OfferType, OfferStatus
    ├── repository/    OfferRepository, OfferSpecifications (recherche multicritère)
    ├── service/       OfferService
    ├── controller/    OfferController
    ├── dto/           OfferRequest, OfferResponse
    ├── messaging/     RabbitMQConfig, OfferPublishedEvent, OfferEventPublisher
    ├── config/        SecurityConfig, KeycloakRoleConverter, OpenApiConfig, DataSeeder
    └── exception/     GlobalExceptionHandler, ApiError, ResourceNotFoundException
```
