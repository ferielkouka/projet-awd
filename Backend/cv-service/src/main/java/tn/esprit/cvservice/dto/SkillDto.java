package tn.esprit.cvservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.esprit.cvservice.entity.SkillLevel;

/** Compétence échangée dans les requêtes et les réponses (JSON, camelCase). */
public record SkillDto(
        @NotBlank(message = "Le nom de la compétence est obligatoire")
        @Size(max = 80, message = "Le nom de la compétence ne doit pas dépasser 80 caractères")
        String skillName,

        @NotNull(message = "Le niveau de la compétence est obligatoire (BEGINNER, INTERMEDIATE, ADVANCED, EXPERT)")
        SkillLevel level) {
}
