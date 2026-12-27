# cv-service

Microservice CV du projet StudHire / JobConnect (Spring Boot 4.2, Java 17, PostgreSQL, Eureka, Keycloak, RabbitMQ).

- Port **8082**, base `cv_db`, route Gateway `/api/cvs/**`
- Swagger UI : http://localhost:8082/swagger-ui.html
- Documentation complète : `Documentation/Services/cv-service.md`
- Tests Postman : `postman/cv-service.postman_collection.json`

## Lancer

1. Créer la base `cv_db` (pgAdmin).
2. Démarrer `Backend/eureka-server` (port 8761).
3. Démarrer Keycloak (port 8180, realm `studhire`), ou définir `SECURITY_ENABLED=false` pour travailler sans token. RabbitMQ est facultatif.
4. Définir la variable d'environnement `DB_PASSWORD`.
5. Lancer `CvServiceApplication` (IntelliJ) ou `./mvnw spring-boot:run`.
6. Vérifier `CV-SERVICE` en **UP** sur http://localhost:8761.

## Docker

```bash
./mvnw clean install
docker build -t cv-service .
```

Ne jamais committer de mot de passe ni de fichier `.env`.
