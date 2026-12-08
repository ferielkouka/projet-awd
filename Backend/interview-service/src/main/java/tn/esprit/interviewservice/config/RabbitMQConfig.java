package tn.esprit.interviewservice.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Communication ASYNCHRONE (RabbitMQ) entre interview-service et application-service.
 * - applicationAcceptedQueue  : application-service -> interview-service (candidature acceptée)
 * - interviewScheduledQueue   : interview-service  -> application-service (entretien planifié)
 * Les deux queues sont déclarées ici (durables) pour qu'aucun message ne soit perdu
 * même si application-service n'est pas encore démarré.
 */
@Configuration
public class RabbitMQConfig {

    public static final String APPLICATION_ACCEPTED_QUEUE = "applicationAcceptedQueue";
    public static final String INTERVIEW_SCHEDULED_QUEUE = "interviewScheduledQueue";

    @Bean
    public Queue applicationAcceptedQueue() {
        return new Queue(APPLICATION_ACCEPTED_QUEUE, true);
    }

    @Bean
    public Queue interviewScheduledQueue() {
        return new Queue(INTERVIEW_SCHEDULED_QUEUE, true);
    }
}
