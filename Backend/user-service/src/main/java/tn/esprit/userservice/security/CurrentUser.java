package tn.esprit.userservice.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import tn.esprit.userservice.entity.Role;

/** Identité de l'appelant, lue dans le token Keycloak (ou les en-têtes X-User-* en mode dev). */
public record CurrentUser(String keycloakId, String username, String email, String firstName, String lastName,
                          Role role, Long companyId) {

    public static CurrentUser from(Authentication auth) {
        Role role = roleOf(auth);
        if (auth instanceof JwtAuthenticationToken token) {
            Jwt jwt = token.getToken();
            return new CurrentUser(jwt.getSubject(), jwt.getClaimAsString("preferred_username"),
                    jwt.getClaimAsString("email"), jwt.getClaimAsString("given_name"),
                    jwt.getClaimAsString("family_name"), role, toLong(jwt.getClaimAsString("companyId")));
        }
        return new CurrentUser(auth.getName(), auth.getName(), null, null, null, role,
                auth.getDetails() instanceof Long companyId ? companyId : null);
    }

    private static Role roleOf(Authentication auth) {
        for (Role role : new Role[]{Role.ADMIN, Role.ENTREPRISE, Role.ETUDIANT}) {
            if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_" + role))) {
                return role;
            }
        }
        throw new AccessDeniedException("Aucun rôle StudHire dans le token");
    }

    static Long toLong(String value) {
        return value != null && value.matches("\\d{1,18}") ? Long.valueOf(value) : null;
    }
}
