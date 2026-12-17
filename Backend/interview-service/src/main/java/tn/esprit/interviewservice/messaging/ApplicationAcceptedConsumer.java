package tn.esprit.interviewservice.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import tn.esprit.interviewservice.config.RabbitMQConfig;

import java.nio.charset.StandardCharsets;

/**
 * Consumer : recoit l'evenement application.accepted publie par application-service
 * (une candidature vient d'etre acceptee -> un entretien peut etre planifie).
 * JSON recu : {"eventType":"application.accepted","applicationId":12,"offerId":3,"studentId":"...",
 *              "companyId":7,"oldStatus":"UNDER_REVIEW","newStatus":"ACCEPTED","occurredAt":"..."}
 */
@Slf4j
@Service
public class ApplicationAcceptedConsumer {

    private final ObjectMapper objectMapper;

    public ApplicationAcceptedConsumer(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = RabbitMQConfig.APPLICATION_ACCEPTED_QUEUE)
    public void recevoirCandidatureAcceptee(Message message) {
        String body = new String(message.getBody(), StandardCharsets.UTF_8);
        try {
            JsonNode event = objectMapper.readTree(body);
            log.info("=== CANDIDATURE ACCEPTEE === candidature {} (etudiant {}, entreprise {}) -> un entretien peut etre planifie",
                    event.path("applicationId").asText(), event.path("studentId").asText(),
                    event.path("companyId").asText());
        } catch (Exception e) {
            // On n'empoisonne pas la file : message illisible -> journalise et ignore
            log.error("Evenement application.accepted illisible ({}) : {}", e.getMessage(), body);
        }
    }
}
