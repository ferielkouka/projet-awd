package tn.esprit.applicationservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tn.esprit.applicationservice.messaging.MessagingConstants;

/**
 * Déclare l'exchange topic commun et la file d'écoute de application-service.
 * RabbitAdmin les crée au premier accès au broker (durables).
 */
@Configuration
public class RabbitMQConfig {

    @Bean
    public TopicExchange studhireExchange() {
        return new TopicExchange(MessagingConstants.EXCHANGE, true, false);
    }

    @Bean
    public Queue interviewScheduledQueue() {
        return new Queue(MessagingConstants.INTERVIEW_SCHEDULED_QUEUE, true);
    }

    @Bean
    public Binding interviewScheduledBinding(Queue interviewScheduledQueue, TopicExchange studhireExchange) {
        return BindingBuilder.bind(interviewScheduledQueue).to(studhireExchange)
                .with(MessagingConstants.INTERVIEW_SCHEDULED);
    }

    /**
     * File destinée à interview-service : déclarée ici aussi pour qu'aucun application.accepted
     * ne soit perdu tant qu'interview-service n'écoute pas encore (messages visibles en "Ready").
     */
    @Bean
    public Queue applicationAcceptedQueue() {
        return new Queue(MessagingConstants.APPLICATION_ACCEPTED_QUEUE, true);
    }

    @Bean
    public Binding applicationAcceptedBinding(Queue applicationAcceptedQueue, TopicExchange studhireExchange) {
        return BindingBuilder.bind(applicationAcceptedQueue).to(studhireExchange)
                .with(MessagingConstants.APPLICATION_ACCEPTED);
    }
}
