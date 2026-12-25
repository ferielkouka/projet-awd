"""
Communication asynchrone (RabbitMQ) : ai-service ecoute "offer.published" sur l'exchange
studhire.events. A chaque nouvelle offre, les recommandations enregistrees sont effacees
pour etre recalculees au prochain appel (elles incluront la nouvelle offre).
"""
import logging
import threading
import time

import pika

from app import config
from app.database import SessionLocal
from app.service import clear_recommendations

log = logging.getLogger("ai-service.rabbitmq")


def _on_message(channel, method, properties, body):
    db = SessionLocal()
    try:
        n = clear_recommendations(db)
        log.info("offer.published recu (%s) : %d recommandations a recalculer", body, n)
    finally:
        db.close()
    channel.basic_ack(method.delivery_tag)


def _consume_forever():
    while True:
        try:
            params = pika.ConnectionParameters(
                host=config.RABBITMQ_HOST, port=config.RABBITMQ_PORT,
                credentials=pika.PlainCredentials(config.RABBITMQ_USERNAME, config.RABBITMQ_PASSWORD))
            channel = pika.BlockingConnection(params).channel()
            channel.exchange_declare(config.EXCHANGE, exchange_type="topic", durable=True)
            channel.queue_declare(config.OFFER_PUBLISHED_QUEUE, durable=True)
            channel.queue_bind(config.OFFER_PUBLISHED_QUEUE, config.EXCHANGE, config.OFFER_PUBLISHED)
            channel.basic_consume(config.OFFER_PUBLISHED_QUEUE, _on_message)
            log.info("En ecoute sur %s / %s", config.EXCHANGE, config.OFFER_PUBLISHED)
            channel.start_consuming()
        except Exception as e:
            # RabbitMQ absent : le service continue a marcher (non bloquant), on reessaie plus tard
            log.warning("RabbitMQ indisponible (%s), nouvel essai dans 10 s", e)
            time.sleep(10)


def start_consumer():
    threading.Thread(target=_consume_forever, daemon=True).start()
