package tn.esprit.interviewservice.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import tn.esprit.interviewservice.entity.Decision;

@Data
public class FeedbackRequest {

    @NotNull
    @Min(1)
    @Max(5)
    private Integer note;          // note de 1 a 5

    @Size(max = 1000)
    private String commentaire;

    @NotNull
    private Decision decision;     // RETENU ou NON_RETENU
}
