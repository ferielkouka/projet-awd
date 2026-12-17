package tn.esprit.applicationservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Pattern Outbox : l'événement est écrit dans la même transaction que le changement métier,
 * puis publié vers RabbitMQ par OutboxRelay. Aucun événement n'est perdu si RabbitMQ est en panne.
 */
@Entity
@Table(name = "outbox_event", indexes = @Index(name = "idx_outbox_status", columnList = "status"))
@Getter
@Setter
@NoArgsConstructor
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant de la candidature concernée. */
    @Column(nullable = false)
    private Long aggregateId;

    /** Type = clé de routage RabbitMQ, ex. application.accepted */
    @Column(nullable = false)
    private String eventType;

    @Lob
    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OutboxStatus status = OutboxStatus.PENDING;

    private int attempts;

    @Column(length = 500)
    private String lastError;

    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime sentAt;
}
