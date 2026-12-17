package tn.esprit.applicationservice.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Corps de POST /api/applications.
 * studentId n'est jamais lu dans le corps : il vient du token JWT.
 */
public record ApplicationRequest(
        @Schema(example = "7")
        @NotNull(message = "offerId est obligatoire") @Positive Long offerId,

        @Schema(example = "4")
        @NotNull(message = "cvId est obligatoire") @Positive Long cvId,

        @Schema(example = "Je suis très motivé par ce stage en Data Science...")
        @JsonProperty("lettreMotivation") @JsonAlias("coverLetter")
        @Size(max = 2000, message = "La lettre de motivation ne doit pas dépasser 2000 caractères")
        String coverLetter
) {}
