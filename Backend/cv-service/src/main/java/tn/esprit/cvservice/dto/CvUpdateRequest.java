package tn.esprit.cvservice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Corps de PUT /api/cvs/{id} : remplacement complet.
 * Un champ omis est remis à vide ; studentId n'est pas modifiable.
 */
public record CvUpdateRequest(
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
