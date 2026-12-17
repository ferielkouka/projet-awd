package tn.esprit.applicationservice.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.applicationservice.entity.OutboxEvent;
import tn.esprit.applicationservice.repository.OutboxEventRepository;

/** Écrit un événement dans la table outbox, DANS la transaction métier en cours. */
@Service
@RequiredArgsConstructor
public class OutboxService {

    private final OutboxEventRepository repository;
    private final ObjectMapper objectMapper;

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(ApplicationEvent event) {
        OutboxEvent outbox = new OutboxEvent();
        outbox.setAggregateId(event.applicationId());
        outbox.setEventType(event.eventType());
        try {
            outbox.setPayload(objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Sérialisation de l'événement impossible", e);
        }
        repository.save(outbox);
    }
}
