package tn.esprit.applicationservice.messaging;

import tn.esprit.applicationservice.entity.Application;
import tn.esprit.applicationservice.entity.ApplicationStatus;

import java.time.LocalDateTime;

/** Contenu JSON des événements application.* publiés dans RabbitMQ. */
public record ApplicationEvent(
        String eventType,
        Long applicationId,
        Long offerId,
        String studentId,
        Long companyId,
        ApplicationStatus oldStatus,
        ApplicationStatus newStatus,
        LocalDateTime occurredAt
) {
    public static ApplicationEvent of(String type, Application a, ApplicationStatus oldStatus) {
        return new ApplicationEvent(type, a.getId(), a.getOfferId(), a.getStudentId(), a.getCompanyId(),
                oldStatus, a.getStatus(), LocalDateTime.now());
    }
}
