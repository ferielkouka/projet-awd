package tn.esprit.userservice.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Exchange topic commun à toute l'équipe ; clé de routage = type d'événement. */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "studhire.events";
    public static final String USER_REGISTERED = "user.registered";
    public static final String USER_STATUS_CHANGED = "user.status-changed";

    @Bean
    public TopicExchange studhireExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public MessageConverter jsonConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
