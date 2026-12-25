"""Configuration par variables d'environnement (meme principe que ${VAR:defaut} en Spring)."""
import os


def _bool(name, default):
    return os.getenv(name, str(default)).lower() in ("1", "true", "yes")


APP_NAME = "ai-service"
PORT = int(os.getenv("PORT", "8087"))

# Base privee du service (Database-per-Service). En local : SQLite, en Docker : PostgreSQL ai_db
DATABASE_URL = os.getenv("DATABASE_URL", "sqlite:///./ai.db")

# Eureka : enregistrement + decouverte de cv-service, offer-service, user-service
EUREKA_ENABLED = _bool("EUREKA_ENABLED", True)
EUREKA_URL = os.getenv("EUREKA_URL", "http://localhost:8761/eureka")
INSTANCE_HOST = os.getenv("INSTANCE_HOST", "localhost")

# Si Eureka est desactive, on appelle les services directement a ces adresses
SERVICE_URLS = {
    "user-service": os.getenv("USER_SERVICE_URL", "http://localhost:8081"),
    "cv-service": os.getenv("CV_SERVICE_URL", "http://localhost:8082"),
    "offer-service": os.getenv("OFFER_SERVICE_URL", "http://localhost:8084"),
}

# Keycloak (realm studhire, roles ETUDIANT / ENTREPRISE / ADMIN)
SECURITY_ENABLED = _bool("SECURITY_ENABLED", True)
KEYCLOAK_ISSUER_URI = os.getenv("KEYCLOAK_ISSUER_URI", "http://localhost:8180/realms/studhire")
# Cles publiques de Keycloak (en Docker : lues par le reseau interne keycloak:8080)
KEYCLOAK_JWKS_URI = os.getenv("KEYCLOAK_JWKS_URI", KEYCLOAK_ISSUER_URI + "/protocol/openid-connect/certs")

# RabbitMQ : exchange commun studhire.events
RABBITMQ_ENABLED = _bool("RABBITMQ_ENABLED", True)
RABBITMQ_HOST = os.getenv("RABBITMQ_HOST", "localhost")
RABBITMQ_PORT = int(os.getenv("RABBITMQ_PORT", "5672"))
RABBITMQ_USERNAME = os.getenv("RABBITMQ_USERNAME", "guest")
RABBITMQ_PASSWORD = os.getenv("RABBITMQ_PASSWORD", "guest")
EXCHANGE = "studhire.events"
OFFER_PUBLISHED = "offer.published"            # cle de routage ecoutee
OFFER_PUBLISHED_QUEUE = "ai-service.offer-published"
