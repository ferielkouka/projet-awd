package tn.esprit.interviewservice.dto;

import lombok.Builder;
import lombok.Data;
import tn.esprit.interviewservice.entity.Decision;

import java.time.LocalDateTime;

@Data
@Builder
public class FeedbackResponse {

    private Long id;
    private Long interviewId;
    private Integer note;
    private String commentaire;
    private Decision decision;
    private LocalDateTime dateCreation;
}
