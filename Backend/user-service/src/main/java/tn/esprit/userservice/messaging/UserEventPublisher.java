package tn.esprit.userservice.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import tn.esprit.userservice.config.RabbitMQConfig;

/** Communication ASYNCHRONE : l'événement part après le commit ; une panne de RabbitMQ n'annule rien. */
@Component
public class UserEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(UserEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public UserEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @TransactionalEventListener
    public void publier(UserEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, event.eventType(), event);
            log.info("{} publié pour l'utilisateur {}", event.eventType(), event.userId());
        } catch (AmqpException e) {
            log.error("RabbitMQ indisponible, {} non envoyé : {}", event.eventType(), e.getMessage());
        }
    }
}
