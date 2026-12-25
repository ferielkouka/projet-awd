package tn.esprit.offerservice;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import tn.esprit.offerservice.entity.OfferType;
import tn.esprit.offerservice.messaging.OfferEventPublisher;
import tn.esprit.offerservice.messaging.OfferPublishedEvent;

import java.net.ConnectException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** Publication de offer.published sur RabbitMQ (test unitaire, sans broker). */
class OfferEventPublisherTests {

    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
    private final OfferEventPublisher publisher = new OfferEventPublisher(rabbitTemplate);

    private final OfferPublishedEvent event = new OfferPublishedEvent("offer.published", 5L, 1L, "Stage Java",
            OfferType.INTERNSHIP, "Dev", "Tunis", List.of("Java"), LocalDate.now().plusMonths(1), LocalDateTime.now());

    @Test
    void envoieSurStudhireEvents_avecLaCleOfferPublished() {
        publisher.onOfferPublished(event);

        verify(rabbitTemplate).convertAndSend("studhire.events", "offer.published", event);
    }

    @Test
    void rabbitMQIndisponible_pasDException() {
        doThrow(new AmqpConnectException(new ConnectException("Connection refused")))
                .when(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));

        // l'offre est deja enregistree : une panne de RabbitMQ ne doit pas remonter jusqu'au client
        assertThatCode(() -> publisher.onOfferPublished(event)).doesNotThrowAnyException();
    }
}
