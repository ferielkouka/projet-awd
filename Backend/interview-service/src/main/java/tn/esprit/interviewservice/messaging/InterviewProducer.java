package tn.esprit.interviewservice.messaging;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.interviewservice.config.RabbitMQConfig;

/**
 * Producer : annonce à application-service qu'un entretien a été planifié (événement interview.scheduled).
 * Asynchrone : on publie le message et on continue, sans attendre de réponse.
 */
@Slf4j
@Service
public class InterviewProducer {

    private final RabbitTemplate rabbitTemplate;

    public InterviewProducer(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void envoyerEntretienPlanifie(String message) {
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.INTERVIEW_SCHEDULED_QUEUE, message);
            System.out.println("Notification envoyée à RabbitMQ : " + message);
        } catch (AmqpException e) {
            // RabbitMQ indisponible : l'entretien reste enregistré, on journalise seulement
            log.error("RabbitMQ indisponible, notification non envoyée : {}", e.getMessage());
        }
    }
}
