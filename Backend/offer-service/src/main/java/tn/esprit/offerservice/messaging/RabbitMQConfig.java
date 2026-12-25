package tn.esprit.offerservice.messaging;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Communication asynchrone : exchange commun de StudHire (type topic, durable),
 * le meme que celui declare par application-service, interview-service, company-service et ai-service.
 * offer-service ne fait que publier : il ne declare aucune file (c'est au consommateur de le faire).
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "studhire.events";
    public static final String OFFER_PUBLISHED = "offer.published";

    @Bean
    public TopicExchange studhireExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    /** Les evenements partent en JSON (lisible par ai-service en Python). */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
