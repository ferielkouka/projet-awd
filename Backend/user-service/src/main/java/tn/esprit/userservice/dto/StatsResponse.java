package tn.esprit.userservice.dto;

import tn.esprit.userservice.entity.Role;
import tn.esprit.userservice.entity.UserStatus;

import java.util.Map;

public record StatsResponse(long total, Map<Role, Long> parRole, Map<UserStatus, Long> parStatut) {
}
