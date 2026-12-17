package tn.esprit.applicationservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import tn.esprit.applicationservice.entity.ApplicationStatus;
import tn.esprit.applicationservice.entity.ApplicationStatusHistory;

import java.time.LocalDateTime;

public record StatusHistoryResponse(
        Long id,
        @JsonProperty("ancienStatut") ApplicationStatus oldStatus,
        @JsonProperty("nouveauStatut") ApplicationStatus newStatus,
        @JsonProperty("dateChangement") LocalDateTime changedAt,
        @JsonProperty("modifiePar") String changedBy
) {
    public static StatusHistoryResponse from(ApplicationStatusHistory h) {
        return new StatusHistoryResponse(h.getId(), h.getOldStatus(), h.getNewStatus(),
                h.getChangedAt(), h.getChangedBy());
    }
}
