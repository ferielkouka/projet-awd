package tn.esprit.applicationservice.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tn.esprit.applicationservice.service.ApplicationService;

import java.nio.charset.StandardCharsets;

/**
 * Consomme interview.scheduled (publié par interview-service) et enregistre la date d'entretien
 * sur la candidature, sans appel REST bloquant.
 * Le message est lu en JSON brut pour accepter aussi bien un objet qu'une chaîne JSON.
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "studhire.messaging.listener.enabled", havingValue = "true", matchIfMissing = true)
public class InterviewEventListener {

    private static final Logger log = LoggerFactory.getLogger(InterviewEventListener.class);

    private final ObjectMapper objectMapper;
    private final ApplicationService applicationService;

    @RabbitListener(queues = MessagingConstants.INTERVIEW_SCHEDULED_QUEUE)
    public void onInterviewScheduled(Message message) {
        String body = new String(message.getBody(), StandardCharsets.UTF_8);
        try {
            InterviewScheduledEvent event = objectMapper.readValue(body, InterviewScheduledEvent.class);
            log.info("Entretien planifié reçu : candidature {} le {}", event.applicationId(), event.dateHeure());
            applicationService.registerInterview(event.applicationId(), event.dateHeure());
        } catch (Exception e) {
            // On n'empoisonne pas la file : message illisible ou candidature inconnue -> journalisé et ignoré
            log.error("Événement interview.scheduled ignoré ({}) : {}", e.getMessage(), body);
        }
    }
}
