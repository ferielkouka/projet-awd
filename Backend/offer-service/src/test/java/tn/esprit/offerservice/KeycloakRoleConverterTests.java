package tn.esprit.offerservice;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import tn.esprit.offerservice.config.KeycloakRoleConverter;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Le claim Keycloak "realm_access.roles" devient des autorites ROLE_xxx. */
class KeycloakRoleConverterTests {

    private final KeycloakRoleConverter converter = new KeycloakRoleConverter();

    private static Jwt jwt(Map<String, Object> claims) {
        Jwt.Builder builder = Jwt.withTokenValue("t").header("alg", "RS256").subject("user");
        claims.forEach(builder::claim);
        return builder.build();
    }

    @Test
    void rolesDuRealm_prefixesROLE() {
        Jwt token = jwt(Map.of("realm_access", Map.of("roles", List.of("ENTREPRISE", "offline_access"))));

        assertThat(converter.convert(token)).extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_ENTREPRISE", "ROLE_offline_access");
    }

    @Test
    void sansClaimRealmAccess_aucunRole() {
        assertThat(converter.convert(jwt(Map.of("scope", "openid")))).isEmpty();
    }

    @Test
    void rolesMalFormes_aucunRole() {
        assertThat(converter.convert(jwt(Map.of("realm_access", Map.of("roles", "ADMIN"))))).isEmpty();
    }
}
