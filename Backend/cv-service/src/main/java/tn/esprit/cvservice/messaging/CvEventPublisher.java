package tn.esprit.cvservice.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Envoie les événements cv.* sur RabbitMQ (la clé de routage est le type d'événement).
 * - AFTER_COMMIT : rien ne part si la transaction échoue.
 * - RabbitMQ indisponible : l'opération sur le CV réussit quand même, l'erreur est journalisée.
 */
@Component
public class CvEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(CvEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public CvEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCvEvent(CvEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, event.eventType(), event);
            log.info("Événement {} publié pour le CV {}", event.eventType(), event.cvId());
        } catch (Exception e) {
            log.warn("Événement {} non publié pour le CV {} (RabbitMQ indisponible ?) : {}",
                    event.eventType(), event.cvId(), e.getMessage());
        }
    }
}
