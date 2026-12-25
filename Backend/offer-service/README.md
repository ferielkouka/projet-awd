# Offer Service

Microservice de gestion des offres de stage et d'emploi (StudHire / JobConnect).

| Élément | Valeur |
|---|---|
| `spring.application.name` | `offer-service` |
| Port | `8084` |
| Base PostgreSQL | `offer_db` (utilisateur `postgres`) |
| Route via la Gateway | `/api/offers/**` |
| Swagger UI | http://localhost:8084/swagger-ui.html |
| Documentation technique | [`Documentation/Services/offer-service.md`](../../Documentation/Services/offer-service.md) |

## Prérequis
- Java 17, PostgreSQL (port 5432) avec une base `offer_db` créée
- Serveur Eureka démarré (`Backend/eureka-server`, port 8761)
- Variable d'environnement `DB_PASSWORD` = mot de passe de l'utilisateur `postgres`
- Keycloak (port 8180, realm `studhire`) pour les écritures, ou `SECURITY_ENABLED=false` en développement

Autres variables (valeurs par défaut = localhost) : `DB_URL`, `DB_USERNAME`, `EUREKA_URL`, `KEYCLOAK_ISSUER_URI`.

## Lancement
1. Démarrer `EurekaServerApplication`.
2. Démarrer `OfferServiceApplication` (avec `DB_PASSWORD` défini).
3. Vérifier `OFFER-SERVICE` en **UP** sur http://localhost:8761.

Les tables `offers` et `offer_required_skills` sont créées automatiquement (`ddl-auto=update`).
Des offres de démonstration sont insérées au premier lancement (`offer.seed.enabled=true`).

## Sécurité
GET ouverts à tous. POST / PUT / DELETE : token Keycloak avec le rôle `ENTREPRISE` ou `ADMIN`
(sans token → 401, rôle `ETUDIANT` → 403).

## RabbitMQ
À chaque création d'offre, l'événement `offer.published` est publié sur l'exchange `studhire.events` (écouté par ai-service).
Variables : `RABBITMQ_HOST`, `RABBITMQ_PORT` (défaut `localhost:5672`). RabbitMQ arrêté : l'offre est quand même créée.

## Endpoints
| Méthode | Endpoint | Description |
|---|---|---|
| POST | `/api/offers` | Publier une offre (201) |
| GET | `/api/offers` | Lister les offres visibles (ACTIVE, date limite non dépassée) |
| GET | `/api/offers/{id}` | Détails d'une offre |
| PUT | `/api/offers/{id}` | Modifier une offre |
| PUT | `/api/offers/{id}/close` | Clôturer une offre (statut CLOSED) |
| DELETE | `/api/offers/{id}` | Supprimer une offre (204) |
| GET | `/api/offers/search` | Filtrer : `type`, `domain`, `location`, `skill`, `educationLevel`, `keyword` |
| GET | `/api/offers/company/{companyId}` | Offres d'une entreprise (tous statuts) |

Entité `Offer` : id, companyId, title, description, type (`INTERNSHIP` / `JOB`), domain, location,
requiredSkills, educationLevel, salary, publicationDate, deadline, status (`ACTIVE` / `CLOSED` / `ARCHIVED`).
`companyId` est une simple référence vers Company Service (pas de clé étrangère SQL).

## Tests
`mvnw test` (base H2 en mémoire, ni PostgreSQL ni Keycloak nécessaires).

## Docker
`mvnw clean install` puis `docker build -t offer-service .` (ou `docker compose up -d --build` à la racine).

## Tests Postman
Importer `Offer-Service.postman_collection.json` (variable `baseUrl` = `http://localhost:8084`).
Pour les POST / PUT / DELETE, ajouter l'en-tête `Authorization: Bearer <token>` (rôle ENTREPRISE).
