package tn.esprit.applicationservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDate;

/**
 * Copie locale (lecture seule) de OfferResponse renvoyé par offer-service
 * (GET /api/offers/{id}, branche main de projet-awd). Champs inutiles ignorés.
 * status : ACTIVE, CLOSED ou ARCHIVED.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OfferDto(
        Long id,
        Long companyId,
        String title,
        String status,
        LocalDate deadline
) {
    /** Même règle que la liste publique d'offer-service : ACTIVE et date limite non dépassée. */
    public boolean isOpen(LocalDate today) {
        return "ACTIVE".equalsIgnoreCase(status)
                && (deadline == null || !deadline.isBefore(today));
    }
}
