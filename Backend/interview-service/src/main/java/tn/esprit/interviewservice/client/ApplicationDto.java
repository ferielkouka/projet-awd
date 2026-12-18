package tn.esprit.interviewservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;

/**
 * Copie locale (lecture seule) de l'ApplicationResponse renvoyée par application-service.
 * Noms de champs = contrat JSON documenté dans Documentation/Services/application-service.md.
 * Les champs inconnus sont ignorés pour ne pas casser si application-service en ajoute.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ApplicationDto(
        Long id,
        Long offerId,
        String studentId,              // id Keycloak (UUID)
        Long cvId,
        Long companyId,                // entreprise de l'offre
        LocalDateTime dateCandidature,
        String statut                  // PENDING, UNDER_REVIEW, ACCEPTED, REJECTED, WITHDRAWN
) {
    public static final String STATUT_ACCEPTE = "ACCEPTED";

    public boolean estAcceptee() {
        return STATUT_ACCEPTE.equalsIgnoreCase(statut);
    }
}
