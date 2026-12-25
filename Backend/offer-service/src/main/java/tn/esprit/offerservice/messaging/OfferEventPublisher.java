package tn.esprit.offerservice.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Envoie offer.published sur RabbitMQ.
 * - AFTER_COMMIT : l'evenement ne part que si l'offre est vraiment enregistree en base.
 * - RabbitMQ indisponible : l'offre reste creee (201), l'erreur est seulement journalisee.
 */
@Component
public class OfferEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OfferEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public OfferEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOfferPublished(OfferPublishedEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, RabbitMQConfig.OFFER_PUBLISHED, event);
            log.info("Evenement {} publie pour l'offre {}", RabbitMQConfig.OFFER_PUBLISHED, event.offerId());
        } catch (Exception e) {
            log.error("Evenement {} non publie pour l'offre {} (RabbitMQ indisponible ?)",
                    RabbitMQConfig.OFFER_PUBLISHED, event.offerId(), e);
        }
    }
}
