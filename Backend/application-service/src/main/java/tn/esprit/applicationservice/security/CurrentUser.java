package tn.esprit.applicationservice.security;

import java.util.Set;

/**
 * Identité de l'appelant, extraite du token JWT (sub, rôles, claim companyId)
 * ou, en mode dev sans Keycloak, des en-têtes X-User-Id / X-User-Roles / X-Company-Id.
 */
public record CurrentUser(String id, Set<Role> roles, Long companyId) {

    public boolean isStudent() {
        return roles.contains(Role.ETUDIANT);
    }

    public boolean isCompany() {
        return roles.contains(Role.ENTREPRISE);
    }

    public boolean isAdmin() {
        return roles.contains(Role.ADMIN);
    }
}
