package tn.esprit.interviewservice.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.interviewservice.config.RabbitMQConfig;
import tn.esprit.interviewservice.entity.Interview;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Producer : annonce a application-service qu'un entretien a ete planifie (evenement interview.scheduled).
 * Asynchrone : on publie le message et on continue, sans attendre de reponse.
 * JSON envoye : {"interviewId":5,"applicationId":12,"dateHeure":"2026-12-20T10:00:00"}
 */
@Slf4j
@Service
public class InterviewProducer {

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public InterviewProducer(RabbitTemplate rabbitTemplate, ObjectMapper objectMapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
    }

    public void envoyerEntretienPlanifie(Interview interview) {
        try {
            Map<String, Object> event = new LinkedHashMap<>();
            event.put("interviewId", interview.getId());
            event.put("applicationId", interview.getApplicationId());
            event.put("dateHeure", interview.getDateHeure().toString());
            String json = objectMapper.writeValueAsString(event);

            Message message = MessageBuilder.withBody(json.getBytes(StandardCharsets.UTF_8))
                    .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                    .setHeader("eventType", RabbitMQConfig.INTERVIEW_SCHEDULED)
                    .build();
            rabbitTemplate.send(RabbitMQConfig.EXCHANGE, RabbitMQConfig.INTERVIEW_SCHEDULED, message);
            log.info("interview.scheduled publie : {}", json);
        } catch (AmqpException e) {
            // RabbitMQ indisponible : l'entretien reste enregistre, on journalise seulement
            log.error("RabbitMQ indisponible, interview.scheduled non envoye : {}", e.getMessage());
        } catch (Exception e) {
            log.error("interview.scheduled non envoye : {}", e.getMessage());
        }
    }
}
