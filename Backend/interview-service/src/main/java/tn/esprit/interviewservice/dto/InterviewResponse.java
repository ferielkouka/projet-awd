package tn.esprit.interviewservice.dto;

import lombok.Builder;
import lombok.Data;
import tn.esprit.interviewservice.entity.InterviewStatus;
import tn.esprit.interviewservice.entity.InterviewType;

import java.time.LocalDateTime;

@Data
@Builder
public class InterviewResponse {

    private Long id;
    private Long applicationId;
    private String studentId;
    private Long companyId;
    private LocalDateTime dateHeure;
    private InterviewType type;
    private String lieu;
    private String lienVisio;
    private InterviewStatus statut;
    private LocalDateTime dateCreation;
}