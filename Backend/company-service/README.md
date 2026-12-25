# company-service (port 8083)

Prérequis : Java 17, PostgreSQL (base `company_db`), Keycloak (8180, realm `studhire`), Eureka (8761), RabbitMQ.

    DB_PASSWORD=... ./mvnw spring-boot:run

Swagger : http://localhost:8083/swagger-ui.html

Événements (exchange `studhire.events`) : `company.status-changed`, `company.verified`.

## docker-compose.yml (à ajouter sous services)

      company-service:
        build: ./Backend/company-service
        ports: ["8083:8083"]
        depends_on: *deps
        environment:
          <<: *jwt
          DB_URL: jdbc:postgresql://postgres:5432/company_db
          DB_PASSWORD: ${POSTGRES_PASSWORD:-postgres}
          EUREKA_URL: http://eureka-server:8761/eureka
          RABBITMQ_HOST: rabbitmq

Ajouter aussi `company_db` dans `docker/postgres/init.sql`.

## Limites
- Le claim `companyId` est renseigné à la main dans Keycloak (attribut utilisateur).
- Un événement est perdu si RabbitMQ est arrêté (pas d'outbox).
- `CompanyUpdatedEvent` n'est pas publié (aucun consommateur).
