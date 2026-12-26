package tn.esprit.cvservice.dto;

import java.time.LocalDateTime;
import java.util.List;

/** Représentation JSON d'un CV (dates au format ISO 8601). */
public record CvResponse(
        Long id,
        String studentId,
        String title,
        String summary,
        String education,
        String experience,
        String languages,
        String fileUrl,
        List<SkillDto> skills,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
