package tn.esprit.userservice.dto;

import jakarta.validation.constraints.NotNull;
import tn.esprit.userservice.entity.UserStatus;

public record StatusRequest(@NotNull(message = "statut obligatoire : ACTIF ou SUSPENDU") UserStatus statut) {
}
