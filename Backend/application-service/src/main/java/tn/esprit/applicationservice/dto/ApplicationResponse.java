package tn.esprit.applicationservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import tn.esprit.applicationservice.entity.Application;
import tn.esprit.applicationservice.entity.ApplicationStatus;
import tn.esprit.applicationservice.entity.WithdrawalReason;

import java.time.LocalDateTime;

/**
 * Contrat JSON publié dans Documentation/Services/application-service.md
 * (consommé notamment par interview-service : dateCandidature, statut).
 */
public record ApplicationResponse(
        Long id,
        Long offerId,
        String studentId,
        Long cvId,
        Long companyId,
        @JsonProperty("lettreMotivation") String coverLetter,
        @JsonProperty("dateCandidature") LocalDateTime applicationDate,
        @JsonProperty("statut") ApplicationStatus status,
        @JsonProperty("raisonRetrait") WithdrawalReason withdrawalReason,
        @JsonProperty("dateEntretien") LocalDateTime interviewDate
) {
    public static ApplicationResponse from(Application a) {
        return new ApplicationResponse(
                a.getId(), a.getOfferId(), a.getStudentId(), a.getCvId(), a.getCompanyId(),
                a.getCoverLetter(), a.getApplicationDate(), a.getStatus(),
                a.getWithdrawalReason(), a.getInterviewDate());
    }
}
