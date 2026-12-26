package tn.esprit.cvservice.messaging;

import tn.esprit.cvservice.entity.Cv;

import java.time.LocalDateTime;

/**
 * Contenu JSON des événements cv.created, cv.updated et cv.deleted.
 * Volontairement minimal : les données personnelles du CV ne circulent pas dans RabbitMQ,
 * un consommateur qui en a besoin appelle GET /api/cvs/{id}.
 */
public record CvEvent(
        String eventType,
        Long cvId,
        String studentId,
        String title,
        LocalDateTime occurredAt) {

    public static CvEvent of(String eventType, Cv cv) {
        return new CvEvent(eventType, cv.getId(), cv.getStudentId(), cv.getTitle(), LocalDateTime.now());
    }
}
