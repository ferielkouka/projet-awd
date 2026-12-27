package tn.esprit.userservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Champs modifiables par l'utilisateur. Nom, email et rôle se changent dans Keycloak. */
public record ProfileRequest(

        @Schema(example = "+21620123456")
        @Pattern(regexp = "^\\+?[0-9]{8,15}$", message = "le téléphone doit contenir 8 à 15 chiffres")
        String phone,

        @Schema(example = "Tunis")
        @Size(max = 100)
        String city,

        @Schema(example = "ESPRIT")
        @Size(max = 150)
        String university,

        @Schema(example = "Bac+5")
        @Size(max = 50)
        String educationLevel
) {
}
