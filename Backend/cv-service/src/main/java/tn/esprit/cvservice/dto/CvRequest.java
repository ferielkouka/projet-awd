package tn.esprit.cvservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Corps de POST /api/cvs : création d'un CV.
 * studentId (UUID Keycloak) est facultatif pour un étudiant connecté : il est lu dans son token.
 * Il est obligatoire pour un ADMIN, et en mode dev (SECURITY_ENABLED=false).
 */
public record CvRequest(
        @Pattern(regexp = "[A-Za-z0-9-]{1,64}",
                message = "studentId doit être un identifiant Keycloak (UUID) : lettres, chiffres et tirets, 64 caractères max")
        String studentId,

        @NotBlank(message = "Le titre est obligatoire")
        @Size(max = 150, message = "Le titre ne doit pas dépasser 150 caractères")
        String title,

        @Size(max = 2000, message = "Le résumé ne doit pas dépasser 2000 caractères")
        String summary,

        @Size(max = 4000, message = "La formation ne doit pas dépasser 4000 caractères")
        String education,

        @Size(max = 4000, message = "L'expérience ne doit pas dépasser 4000 caractères")
        String experience,

        @Size(max = 255, message = "Les langues ne doivent pas dépasser 255 caractères")
        String languages,

        @Size(max = 500, message = "fileUrl ne doit pas dépasser 500 caractères")
        String fileUrl,

        @Valid
        @Size(max = 50, message = "Un CV ne peut pas contenir plus de 50 compétences")
        List<SkillDto> skills) {
}
