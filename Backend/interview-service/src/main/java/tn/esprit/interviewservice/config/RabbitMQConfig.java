package tn.esprit.interviewservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Communication ASYNCHRONE (RabbitMQ) entre interview-service et application-service.
 * Contrat commun StudHire (identique a application-service) :
 * - exchange topic "studhire.events" ; cle de routage = type d'evenement
 * - application.accepted  : application-service -> interview-service (file interview-service.application-accepted)
 * - interview.scheduled   : interview-service  -> application-service (file application-service.interview-scheduled)
 * Exchange, file et liaison sont durables et declares des deux cotes (declaration idempotente) :
 * aucun message n'est perdu meme si l'autre service n'est pas encore demarre.
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "studhire.events";

    public static final String APPLICATION_ACCEPTED = "application.accepted";
    public static final String APPLICATION_ACCEPTED_QUEUE = "interview-service.application-accepted";

    public static final String INTERVIEW_SCHEDULED = "interview.scheduled";

    @Bean
    public TopicExchange studhireExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue applicationAcceptedQueue() {
        return new Queue(APPLICATION_ACCEPTED_QUEUE, true);
    }

    @Bean
    public Binding applicationAcceptedBinding(Queue applicationAcceptedQueue, TopicExchange studhireExchange) {
        return BindingBuilder.bind(applicationAcceptedQueue).to(studhireExchange).with(APPLICATION_ACCEPTED);
    }
}
