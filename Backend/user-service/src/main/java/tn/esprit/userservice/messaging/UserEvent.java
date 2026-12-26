package tn.esprit.userservice.messaging;

import tn.esprit.userservice.entity.Role;
import tn.esprit.userservice.entity.User;
import tn.esprit.userservice.entity.UserStatus;

import java.time.LocalDateTime;

public record UserEvent(String eventType, Long userId, String keycloakId, Role role, UserStatus statut,
                        LocalDateTime occurredAt) {

    public static UserEvent of(String eventType, User u) {
        return new UserEvent(eventType, u.getId(), u.getKeycloakId(), u.getRole(), u.getStatut(),
                LocalDateTime.now());
    }
}
