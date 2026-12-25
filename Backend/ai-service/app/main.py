"""Point d'entree : python -m uvicorn app.main:app --port 8087  (Swagger : /docs)."""
import logging
from contextlib import asynccontextmanager

import py_eureka_client.eureka_client as eureka_client
from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse

from app import config
from app.clients import NotFound, ServiceUnavailable
from app.controller import router
from app.database import Base, engine

logging.basicConfig(level=logging.INFO)


@asynccontextmanager
async def lifespan(app: FastAPI):
    Base.metadata.create_all(engine)  # cree les tables (comme ddl-auto=update)
    if config.EUREKA_ENABLED:
        await eureka_client.init_async(eureka_server=config.EUREKA_URL, app_name=config.APP_NAME,
                                       instance_host=config.INSTANCE_HOST, instance_port=config.PORT,
                                       health_check_url=f"http://{config.INSTANCE_HOST}:{config.PORT}/health")
    if config.RABBITMQ_ENABLED:
        from app.messaging import start_consumer
        start_consumer()
    yield
    if config.EUREKA_ENABLED:
        await eureka_client.stop_async()


app = FastAPI(title="StudHire - AI Recommendation Service",
              description="Recommandations d'offres et score de compatibilite explicable",
              version="1.0", lifespan=lifespan,
              openapi_url="/v3/api-docs", docs_url="/swagger-ui.html")
app.include_router(router)


@app.get("/health", include_in_schema=False)
def health():
    return {"status": "UP"}


@app.exception_handler(NotFound)
def not_found(request: Request, e: NotFound):
    return JSONResponse(status_code=404, content={"message": str(e)})


@app.exception_handler(ServiceUnavailable)
def unavailable(request: Request, e: ServiceUnavailable):
    return JSONResponse(status_code=503, content={"message": str(e)})
