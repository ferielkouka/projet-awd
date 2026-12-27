# user-service – Documentation technique

## 1. Responsabilité

**user-service** gère les **profils des comptes** liés à Keycloak. Il ne stocke aucun mot de passe : la connexion, les rôles et les jetons JWT sont gérés par Keycloak.

- **Bounded Context** : Utilisateur
- **Technologie** : Spring Boot 3.5.6, Spring Cloud 2025.0.0, Java 17
- **Port** : 8081
- **Nom Eureka** : `USER-SERVICE`
- **Base** : PostgreSQL `user_db`, table `users`
- **Responsable** : Farouk Kbada

## 2. Modèle de données

| Attribut | Type | Origine |
|---|---|---|
| id | Long | Généré par la base |
| keycloakId | String | `sub` du token (UUID), unique |
| username, email, firstName, lastName | String | Token Keycloak |
| role | ETUDIANT / ENTREPRISE / ADMIN | Token Keycloak |
| companyId | Long | Claim `companyId` (ENTREPRISE) |
| statut | ACTIF / SUSPENDU | Admin |
| phone, city, university, educationLevel | String | Utilisateur |
| createdAt | LocalDateTime | Date de création |

**Deux identifiants** : cv-service et ai-service utilisent un `studentId` numérique, application-service et interview-service l'UUID Keycloak. `GET /api/users/{id}` accepte les deux, ce qui permet de passer de l'un à l'autre.

## 3. API REST

| Méthode | URI | Accès | Succès | Erreurs |
|---|---|---|---|---|
| GET | `/api/users/me` | connecté | 200 | 401, 403 |
| PUT | `/api/users/me` | connecté | 200 | 400, 401, 403 |
| GET | `/api/users/me/cvs` | ETUDIANT | 200 | 401, 403, 502, 503 |
| GET | `/api/users/{id}` | soi-même, ADMIN, ENTREPRISE (étudiants) | 200 | 401, 404 |
| GET | `/api/users?role=&statut=` | ADMIN | 200 | 401, 403 |
| GET | `/api/users/stats` | ADMIN | 200 | 401, 403 |
| PATCH | `/api/users/{id}/status` `{ "statut": "SUSPENDU" }` | ADMIN | 200 | 400, 401, 403, 404, 409 |
| DELETE | `/api/users/{id}` | ADMIN | 204 | 401, 403, 404, 409 |

Erreurs au format Problem Details. Swagger : http://localhost:8081/swagger-ui.html

### Règles métier

- Le profil est créé au premier appel de `/me`, puis synchronisé avec le token.
- Un compte suspendu reçoit 403 sur `/me`. Il peut encore se connecter à Keycloak et utiliser les autres services tant qu'ils n'écoutent pas `user.status-changed`.
- Un profil non autorisé renvoie 404 et non 403, pour ne pas révéler qu'il existe.
- Un admin ne peut ni se suspendre ni se supprimer (409).

## 4. Communication

| Sens | Service | Mode | Contenu |
|---|---|---|---|
| Appelle | cv-service | Synchrone (OpenFeign + circuit breaker) | `GET /api/cvs/student/{id}` avec l'id numérique |
| Appelé par | ai-service | Synchrone | `GET /api/users/{id}` |
| Publie | exchange `studhire.events` | Asynchrone | `user.registered`, `user.status-changed` |

```json
{ "eventType": "user.status-changed", "userId": 1, "keycloakId": "4d24...", "role": "ETUDIANT", "statut": "SUSPENDU", "occurredAt": "2026-12-26T14:00:00" }
```

Aucun service ne consomme encore ces deux événements.

## 5. Lancement

```bash
cd Backend/user-service
DB_PASSWORD=... ./mvnw spring-boot:run                      # PostgreSQL, base user_db
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2        # démo sans PostgreSQL
./mvnw test                                                 # tests sans aucun outil externe
```

Docker : `./mvnw clean install`, puis `docker compose up -d --build user-service` à la racine. Si le volume PostgreSQL existe déjà, `init.sql` n'est pas rejoué : créer la base avec `docker compose exec postgres createdb -U postgres user_db`.

Comptes de test du realm `studhire` : `ines / ines123`, `recruteur / recruteur123`, `admin / admin123`.
