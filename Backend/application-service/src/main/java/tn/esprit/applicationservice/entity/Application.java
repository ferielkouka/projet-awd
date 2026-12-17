package tn.esprit.applicationservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Candidature d'un étudiant à une offre.
 * offerId, studentId, cvId et companyId sont de simples identifiants (Database per Service) :
 * aucune clé étrangère vers les bases des autres microservices.
 */
@Entity
@Table(name = "application",
        uniqueConstraints = @UniqueConstraint(name = "uk_application_student_offer",
                columnNames = {"student_id", "offer_id"}))
@Getter
@Setter
@NoArgsConstructor
public class Application {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long offerId;

    @Column(nullable = false)
    private String studentId;

    @Column(nullable = false)
    private Long cvId;

    /** Entreprise propriétaire de l'offre, copiée depuis offer-service au dépôt. */
    private Long companyId;

    @Column(length = 2000)
    private String coverLetter;

    @Column(nullable = false)
    private LocalDateTime applicationDate = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ApplicationStatus status = ApplicationStatus.PENDING;

    @Enumerated(EnumType.STRING)
    private WithdrawalReason withdrawalReason;

    /** Renseignée à la réception de l'événement interview.scheduled. */
    private LocalDateTime interviewDate;

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("changedAt ASC, id ASC")
    private List<ApplicationStatusHistory> statusHistory = new ArrayList<>();

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt DESC, id DESC")
    private List<ApplicationNote> notes = new ArrayList<>();

    /** Change le statut et trace le changement dans l'historique. */
    public ApplicationStatusHistory changeStatus(ApplicationStatus newStatus, String changedBy) {
        ApplicationStatusHistory history = new ApplicationStatusHistory();
        history.setApplication(this);
        history.setOldStatus(this.status);
        history.setNewStatus(newStatus);
        history.setChangedBy(changedBy);
        this.statusHistory.add(history);
        this.status = newStatus;
        return history;
    }
}
