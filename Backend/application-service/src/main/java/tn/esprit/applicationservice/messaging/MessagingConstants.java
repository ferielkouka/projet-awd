package tn.esprit.applicationservice.messaging;

/** Noms partagés avec les autres services (à communiquer à l'équipe). */
public final class MessagingConstants {

    private MessagingConstants() {
    }

    /** Exchange topic commun StudHire : la clé de routage = type d'événement. */
    public static final String EXCHANGE = "studhire.events";

    public static final String APPLICATION_SUBMITTED = "application.submitted";
    public static final String APPLICATION_STATUS_CHANGED = "application.status-changed";
    public static final String APPLICATION_ACCEPTED = "application.accepted";
    public static final String APPLICATION_WITHDRAWN = "application.withdrawn";

    /** File lue par interview-service pour application.accepted. */
    public static final String APPLICATION_ACCEPTED_QUEUE = "interview-service.application-accepted";

    /** Événement publié par interview-service, consommé ici. */
    public static final String INTERVIEW_SCHEDULED = "interview.scheduled";
    public static final String INTERVIEW_SCHEDULED_QUEUE = "application-service.interview-scheduled";
}
