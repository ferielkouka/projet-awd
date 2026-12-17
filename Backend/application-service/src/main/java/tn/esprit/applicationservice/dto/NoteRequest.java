package tn.esprit.applicationservice.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Corps de POST /api/applications/{id}/notes : { "contenu": "..." } */
public record NoteRequest(
        @JsonProperty("contenu") @JsonAlias("content")
        @NotBlank(message = "contenu est obligatoire")
        @Size(max = 2000, message = "La note ne doit pas dépasser 2000 caractères")
        String content
) {}
