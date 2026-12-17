package tn.esprit.applicationservice.messaging;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import tn.esprit.applicationservice.entity.OutboxEvent;
import tn.esprit.applicationservice.entity.OutboxStatus;
import tn.esprit.applicationservice.repository.OutboxEventRepository;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class OutboxRelayTest {

    private OutboxEvent event() {
        OutboxEvent e = new OutboxEvent();
        e.setId(1L);
        e.setAggregateId(12L);
        e.setEventType("application.accepted");
        e.setPayload("{\"applicationId\":12}");
        return e;
    }

    @Test
    void publie_puis_marque_sent() {
        OutboxEventRepository repo = mock(OutboxEventRepository.class);
        RabbitTemplate rabbit = mock(RabbitTemplate.class);
        OutboxEvent e = event();
        when(repo.findTop50ByStatusOrderByIdAsc(OutboxStatus.PENDING)).thenReturn(List.of(e));
        OutboxRelay relay = new OutboxRelay(repo, rabbit);
        ReflectionTestUtils.setField(relay, "maxAttempts", 3);

        relay.publishPending();

        verify(rabbit).send(eq("studhire.events"), eq("application.accepted"), any(Message.class));
        assertThat(e.getStatus()).isEqualTo(OutboxStatus.SENT);
        assertThat(e.getSentAt()).isNotNull();
    }

    @Test
    void rabbitmq_arrete_l_evenement_reste_pending() {
        OutboxEventRepository repo = mock(OutboxEventRepository.class);
        RabbitTemplate rabbit = mock(RabbitTemplate.class);
        OutboxEvent e = event();
        when(repo.findTop50ByStatusOrderByIdAsc(OutboxStatus.PENDING)).thenReturn(List.of(e));
        doThrow(new AmqpConnectException(new RuntimeException("Connection refused")))
                .when(rabbit).send(any(String.class), any(String.class), any(Message.class));
        OutboxRelay relay = new OutboxRelay(repo, rabbit);
        ReflectionTestUtils.setField(relay, "maxAttempts", 3);

        relay.publishPending();

        assertThat(e.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(e.getAttempts()).isEqualTo(1);
    }
}
