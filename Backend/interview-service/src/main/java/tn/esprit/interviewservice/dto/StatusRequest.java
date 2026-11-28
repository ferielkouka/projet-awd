package tn.esprit.interviewservice.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import tn.esprit.interviewservice.entity.InterviewStatus;

@Data
public class StatusRequest {

    @NotNull
    private InterviewStatus statut;   // PLANIFIE, REALISE ou ANNULE
}