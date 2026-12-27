package tn.esprit.userservice.dto;

import tn.esprit.userservice.entity.Role;
import tn.esprit.userservice.entity.User;
import tn.esprit.userservice.entity.UserStatus;

import java.time.LocalDateTime;

public record UserResponse(Long id, String keycloakId, String username, String email, String firstName,
                           String lastName, Role role, UserStatus statut, Long companyId, String phone,
                           String city, String university, String educationLevel, LocalDateTime createdAt) {

    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getKeycloakId(), u.getUsername(), u.getEmail(), u.getFirstName(),
                u.getLastName(), u.getRole(), u.getStatut(), u.getCompanyId(), u.getPhone(),
                u.getCity(), u.getUniversity(), u.getEducationLevel(), u.getCreatedAt());
    }
}
