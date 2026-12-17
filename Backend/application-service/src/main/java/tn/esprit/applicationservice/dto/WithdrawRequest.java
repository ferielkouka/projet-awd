package tn.esprit.applicationservice.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import tn.esprit.applicationservice.entity.WithdrawalReason;

/** Corps facultatif de DELETE /api/applications/{id} : { "raison": "OTHER" } */
public record WithdrawRequest(
        @JsonProperty("raison") @JsonAlias("reason") WithdrawalReason reason
) {}
