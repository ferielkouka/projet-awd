package tn.esprit.applicationservice.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import tn.esprit.applicationservice.entity.ApplicationStatus;

/** Corps de PATCH /api/applications/{id}/status : { "statut": "UNDER_REVIEW" } */
public record UpdateStatusRequest(
        @JsonProperty("statut") @JsonAlias("status")
        @NotNull(message = "statut est obligatoire (UNDER_REVIEW, ACCEPTED, REJECTED)")
        ApplicationStatus status
) {}
