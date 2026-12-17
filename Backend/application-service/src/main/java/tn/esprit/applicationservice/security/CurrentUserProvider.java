package tn.esprit.applicationservice.security;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import tn.esprit.applicationservice.exception.UnauthenticatedException;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

@Component
public class CurrentUserProvider {

    /** Utilisateur connecté, ou vide si la requête est anonyme. */
    public Optional<CurrentUser> find() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        Set<Role> roles = EnumSet.noneOf(Role.class);
        for (GrantedAuthority ga : auth.getAuthorities()) {
            Role.parse(ga.getAuthority()).ifPresent(roles::add);
        }
        Long companyId = null;
        if (auth.getPrincipal() instanceof Jwt jwt) {
            companyId = toLong(jwt.getClaims().get("companyId"));
        } else if (auth.getDetails() instanceof Long id) {
            companyId = id;
        }
        return Optional.of(new CurrentUser(auth.getName(), roles, companyId));
    }

    public CurrentUser require() {
        return find().orElseThrow(() -> new UnauthenticatedException(
                "Authentification requise : envoyez un token Keycloak (Authorization: Bearer ...)."));
    }

    static Long toLong(Object value) {
        if (value == null) return null;
        if (value instanceof Number n) return n.longValue();
        try {
            return Long.valueOf(value.toString().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
