package tn.esprit.cvservice.mapper;

import tn.esprit.cvservice.dto.CvResponse;
import tn.esprit.cvservice.dto.SkillDto;
import tn.esprit.cvservice.entity.Cv;
import tn.esprit.cvservice.entity.CvSkill;

import java.util.List;

/** Conversion entité <-> DTO : l'API n'expose jamais directement les entités JPA. */
public final class CvMapper {

    private CvMapper() {
    }

    public static CvResponse toResponse(Cv cv) {
        List<SkillDto> skills = cv.getSkills().stream()
                .map(s -> new SkillDto(s.getSkillName(), s.getLevel()))
                .toList();
        return new CvResponse(
                cv.getId(),
                cv.getStudentId(),
                cv.getTitle(),
                cv.getSummary(),
                cv.getEducation(),
                cv.getExperience(),
                cv.getLanguages(),
                cv.getFileUrl(),
                skills,
                cv.getCreatedAt(),
                cv.getUpdatedAt());
    }

    public static CvSkill toSkill(SkillDto dto) {
        CvSkill skill = new CvSkill();
        skill.setSkillName(dto.skillName().trim());
        skill.setLevel(dto.level());
        return skill;
    }

    public static List<CvSkill> toSkills(List<SkillDto> dtos) {
        if (dtos == null) {
            return List.of();
        }
        return dtos.stream().map(CvMapper::toSkill).toList();
    }
}
