package tn.esprit.companyservice;

import org.slf4j.*;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.*;
import org.springframework.context.annotation.*;
import org.springframework.transaction.event.TransactionalEventListener;

@Configuration
public class Messaging {
    static final String EXCHANGE = "studhire.events";
    private static final Logger log = LoggerFactory.getLogger(Messaging.class);

    @Bean TopicExchange studhireExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean MessageConverter jsonConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean Publisher publisher(RabbitTemplate rabbit) {
        return new Publisher(rabbit);
    }

    static class Publisher {
        private final RabbitTemplate rabbit;
        Publisher(RabbitTemplate rabbit) { this.rabbit = rabbit; }

        // envoyé seulement après le commit ; une panne de RabbitMQ n'annule pas la validation
        @TransactionalEventListener
        public void on(CompanyEvent e) {
            try {
                rabbit.convertAndSend(EXCHANGE, e.eventType(), e);
            } catch (Exception ex) {
                log.error("Événement {} non publié pour l'entreprise {}", e.eventType(), e.companyId(), ex);
            }
        }
    }
}
