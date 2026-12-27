package tn.esprit.userservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;

/** Copie locale (lecture seule) des champs utiles de CvResponse (cv-service). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CvDto(Long id, String title, String summary, LocalDateTime updatedAt) {
}
