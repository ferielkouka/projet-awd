package tn.esprit.interviewservice.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import tn.esprit.interviewservice.entity.InterviewType;

import java.time.LocalDateTime;

@Data
public class InterviewRequest {

    @NotNull
    private Long applicationId;

    private String studentId;

    private Long companyId;

    @NotNull
    @Future
    private LocalDateTime dateHeure;

    @NotNull
    private InterviewType type;

    private String lieu;

    private String lienVisio;
}