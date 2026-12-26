package tn.esprit.cvservice.messaging;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Exchange commun de StudHire (topic, durable), le même que dans les autres services.
 * cv-service ne fait que publier : c'est au consommateur de déclarer sa file.
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "studhire.events";

    public static final String CV_CREATED = "cv.created";
    public static final String CV_UPDATED = "cv.updated";
    public static final String CV_DELETED = "cv.deleted";

    @Bean
    public TopicExchange studhireExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    /** Les événements partent en JSON (lisibles par ai-service en Python). */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
