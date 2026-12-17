package tn.esprit.applicationservice.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Copie locale (lecture seule) de CvResponse renvoyé par cv-service (GET /api/cvs/{id}).
 * cv-service stocke studentId en nombre (Long) : on le lit en String pour pouvoir
 * le comparer aussi bien à "4" qu'à un UUID Keycloak.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CvDto(
        Long id,
        String studentId,
        String title
) {}
