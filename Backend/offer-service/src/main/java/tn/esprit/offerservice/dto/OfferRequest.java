package tn.esprit.offerservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import tn.esprit.offerservice.entity.OfferType;

import java.time.LocalDate;
import java.util.List;

@Schema(description = "Données pour créer ou modifier une offre")
public record OfferRequest(

        @Schema(description = "Identifiant de l'entreprise (Company Service)", example = "1")
        @NotNull(message = "companyId est obligatoire")
        @Positive(message = "companyId doit être positif")
        Long companyId,

        @Schema(example = "Stage Data Scientist")
        @NotBlank(message = "Le titre est obligatoire")
        @Size(max = 150, message = "Le titre ne doit pas dépasser 150 caractères")
        String title,

        @Schema(example = "Stage de 6 mois sur des projets de machine learning.")
        @NotBlank(message = "La description est obligatoire")
        @Size(max = 4000, message = "La description ne doit pas dépasser 4000 caractères")
        String description,

        @Schema(description = "INTERNSHIP ou JOB", example = "INTERNSHIP")
        @NotNull(message = "Le type est obligatoire (INTERNSHIP ou JOB)")
        OfferType type,

        @Schema(example = "Data Science")
        @Size(max = 100)
        String domain,

        @Schema(example = "Tunis")
        @Size(max = 100)
        String location,

        @Schema(example = "[\"Python\", \"SQL\", \"Machine Learning\"]")
        List<String> requiredSkills,

        @Schema(example = "Bac+5")
        @Size(max = 100)
        String educationLevel,

        @Schema(example = "1200.0")
        @PositiveOrZero(message = "Le salaire ne peut pas être négatif")
        Double salary,

        @Schema(description = "Date limite de candidature", example = "2027-03-31")
        @FutureOrPresent(message = "La date limite ne peut pas être dans le passé")
        LocalDate deadline
) {
}
