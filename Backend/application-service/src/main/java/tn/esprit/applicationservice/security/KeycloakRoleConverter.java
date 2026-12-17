package tn.esprit.applicationservice.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Lit les rôles Keycloak dans realm_access.roles et resource_access.{client}.roles,
 * puis les transforme en autorités ROLE_ETUDIANT / ROLE_ENTREPRISE / ROLE_ADMIN.
 */
public class KeycloakRoleConverter implements Converter<Jwt, Collection<GrantedAuthority>> {

    @Override
    public Collection<GrantedAuthority> convert(Jwt jwt) {
        Set<GrantedAuthority> authorities = new HashSet<>();
        addRoles(jwt.getClaim("realm_access"), authorities);
        Map<String, Object> resourceAccess = jwt.getClaim("resource_access");
        if (resourceAccess != null) {
            resourceAccess.values().forEach(client -> addRoles(client, authorities));
        }
        return authorities;
    }

    @SuppressWarnings("unchecked")
    private void addRoles(Object container, Set<GrantedAuthority> authorities) {
        if (container instanceof Map<?, ?> map && map.get("roles") instanceof Collection<?> roles) {
            for (Object r : roles) {
                Role.parse(String.valueOf(r))
                        .ifPresent(role -> authorities.add(new SimpleGrantedAuthority(role.authority())));
            }
        }
    }
}
