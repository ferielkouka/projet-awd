package tn.esprit.interviewservice.messaging;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;
import tn.esprit.interviewservice.config.RabbitMQConfig;

/**
 * Consumer : reçoit l'événement application.accepted publié par application-service
 * (une candidature vient d'être acceptée -> un entretien peut être planifié).
 */
@Service
public class ApplicationAcceptedConsumer {

    @RabbitListener(queues = RabbitMQConfig.APPLICATION_ACCEPTED_QUEUE)
    public void recevoirCandidatureAcceptee(String message) {
        System.out.println("===========================");
        System.out.println("   CANDIDATURE ACCEPTEE     ");
        System.out.println("===========================");
        System.out.println(message);
        System.out.println("-> un entretien peut être planifié");
        System.out.println("===========================");
    }
}
