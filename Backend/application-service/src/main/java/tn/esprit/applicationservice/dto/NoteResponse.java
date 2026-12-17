package tn.esprit.applicationservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import tn.esprit.applicationservice.entity.ApplicationNote;

import java.time.LocalDateTime;

public record NoteResponse(
        Long id,
        Long applicationId,
        @JsonProperty("auteurId") String authorId,
        @JsonProperty("contenu") String content,
        @JsonProperty("dateCreation") LocalDateTime createdAt
) {
    public static NoteResponse from(ApplicationNote n) {
        return new NoteResponse(n.getId(), n.getApplication().getId(), n.getAuthorId(),
                n.getContent(), n.getCreatedAt());
    }
}
