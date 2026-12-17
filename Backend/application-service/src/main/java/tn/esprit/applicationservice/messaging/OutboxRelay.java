package tn.esprit.applicationservice.messaging;

import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.applicationservice.entity.OutboxEvent;
import tn.esprit.applicationservice.entity.OutboxStatus;
import tn.esprit.applicationservice.repository.OutboxEventRepository;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Relais Outbox : toutes les N secondes, publie dans RabbitMQ les événements PENDING.
 * Si RabbitMQ est arrêté, l'événement reste PENDING et sera renvoyé plus tard (aucune perte).
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "studhire.outbox.relay.enabled", havingValue = "true", matchIfMissing = true)
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private final OutboxEventRepository repository;
    private final RabbitTemplate rabbitTemplate;

    @Value("${studhire.outbox.max-attempts:20}")
    private int maxAttempts;

    @Scheduled(fixedDelayString = "${studhire.outbox.relay-interval-ms:5000}")
    @Transactional
    public void publishPending() {
        List<OutboxEvent> batch = repository.findTop50ByStatusOrderByIdAsc(OutboxStatus.PENDING);
        for (OutboxEvent event : batch) {
            try {
                Message message = MessageBuilder.withBody(event.getPayload().getBytes(StandardCharsets.UTF_8))
                        .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                        .setContentEncoding("UTF-8")
                        .setMessageId("outbox-" + event.getId())
                        .setHeader("eventType", event.getEventType())
                        .build();
                rabbitTemplate.send(MessagingConstants.EXCHANGE, event.getEventType(), message);
                event.setStatus(OutboxStatus.SENT);
                event.setSentAt(LocalDateTime.now());
                log.info("Événement publié dans RabbitMQ : {} (candidature {})",
                        event.getEventType(), event.getAggregateId());
            } catch (AmqpException e) {
                event.setAttempts(event.getAttempts() + 1);
                event.setLastError(truncate(e.getMessage()));
                if (event.getAttempts() >= maxAttempts) {
                    event.setStatus(OutboxStatus.FAILED);
                }
                log.warn("RabbitMQ indisponible, événement {} conservé (tentative {}) : {}",
                        event.getId(), event.getAttempts(), e.getMessage());
                break; // inutile d'insister sur le reste du lot : on réessaiera au prochain passage
            }
        }
    }

    private static String truncate(String s) {
        if (s == null) return null;
        return s.length() > 500 ? s.substring(0, 500) : s;
    }
}
